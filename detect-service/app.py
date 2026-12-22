"""
电动车辅助驾驶感知与预警平台 —— 目标检测服务（YOLOv8 + Flask）

职责：只做“画面 -> 目标框”这一件事，测距、分级、预警、去重等业务逻辑全部由 Spring Boot 承担。
启动：python app.py --port 5001
接口：
  GET  /health            服务与模型状态
  POST /api/detect        form-data(file=图片)   -> 目标列表
  POST /api/detect-video  form-data(file=视频)   -> 按固定间隔抽帧后的逐帧目标列表
"""
import argparse
import base64
import os
import tempfile
import time

import numpy as np
from flask import Flask, jsonify, request

app = Flask(__name__)

# 与 COCO 数据集中“道路前方目标”相关的类别，其余类别（杯子、键盘等）直接丢弃
RELEVANT_CLASSES = {
    0: ("person", "行人"),
    1: ("bicycle", "非机动车"),
    2: ("car", "小汽车"),
    3: ("motorcycle", "摩托车"),
    5: ("bus", "公交车"),
    7: ("truck", "货车"),
    9: ("traffic light", "交通信号灯"),
    11: ("stop sign", "停止标志"),
}

MODEL = None
MODEL_NAME = "yolov8n.pt"
DEVICE = "cpu"
CONF_THRESHOLD = 0.35

# 视频抽帧时对“上传帧”的宽度上限，避免把 4K 原图塞进 JSON
THUMB_MAX_WIDTH = 960
# 单次视频请求最多分析的帧数（防止长视频把请求拖死）
MAX_VIDEO_FRAMES = 12


def load_model(path: str, device: str):
    """延迟导入 ultralytics，便于在没有模型的机器上也能启动服务并给出明确提示"""
    from ultralytics import YOLO

    global MODEL, MODEL_NAME, DEVICE
    MODEL = YOLO(path)
    MODEL_NAME = path
    DEVICE = device
    # 预热一次，避免首张图片耗时过长
    dummy = np.zeros((640, 640, 3), dtype=np.uint8)
    MODEL.predict(dummy, imgsz=640, conf=CONF_THRESHOLD, device=DEVICE, verbose=False)
    print(f"[detect-service] 模型加载完成：{path}，设备：{DEVICE}", flush=True)


def collect_objects(result, width: int, height: int):
    """把 ultralytics 的检测结果整理成前端/后端好用的结构（只保留道路相关类别）"""
    objects = []
    for box in result.boxes:
        class_id = int(box.cls.item())
        if class_id not in RELEVANT_CLASSES:
            continue
        label, label_cn = RELEVANT_CLASSES[class_id]
        x1, y1, x2, y2 = [float(v) for v in box.xyxy[0].tolist()]
        x1, y1 = max(0.0, x1), max(0.0, y1)
        x2, y2 = min(float(width), x2), min(float(height), y2)
        objects.append({
            "label": label,
            "label_cn": label_cn,
            "class_id": class_id,
            "confidence": round(float(box.conf.item()), 4),
            "bbox": [round(x1), round(y1), round(x2 - x1), round(y2 - y1)],
        })
    # 按置信度从高到低，前端可直接使用
    objects.sort(key=lambda item: item["confidence"], reverse=True)
    return objects


def encode_thumb(frame, max_width: int = THUMB_MAX_WIDTH):
    """把单帧压成宽度不超过 max_width 的 JPEG，并以 base64 返回，供后端挑选最危险帧入库"""
    import cv2

    height, width = frame.shape[:2]
    scale = min(1.0, float(max_width) / float(width))
    if scale < 1.0:
        frame = cv2.resize(frame, (int(width * scale), int(height * scale)))
    ok, buffer = cv2.imencode(".jpg", frame, [cv2.IMWRITE_JPEG_QUALITY, 82])
    if not ok:
        return None
    return base64.b64encode(buffer.tobytes()).decode("ascii")


@app.get("/health")
def health():
    from ultralytics import __version__ as yolo_version

    return jsonify({
        "status": "ok" if MODEL is not None else "model_missing",
        "model": MODEL_NAME,
        "device": DEVICE,
        "conf_threshold": CONF_THRESHOLD,
        "ultralytics": yolo_version,
    })


@app.post("/api/detect")
def detect():
    if MODEL is None:
        return jsonify({"error": "模型未加载，请检查 models 目录"}), 503

    file = request.files.get("file")
    if file is None:
        return jsonify({"error": "缺少图片文件（form-data 字段名 file）"}), 400

    raw = file.read()
    if not raw:
        return jsonify({"error": "图片内容为空"}), 400

    # 用 OpenCV 解码，兼容 jpg/png/webp/bmp，并统一转成 BGR 供 YOLO 使用
    import cv2

    image = cv2.imdecode(np.frombuffer(raw, dtype=np.uint8), cv2.IMREAD_COLOR)
    if image is None:
        return jsonify({"error": "图片解码失败，请上传常见格式的道路图片"}), 400

    height, width = image.shape[:2]
    begin = time.time()
    results = MODEL.predict(image, imgsz=640, conf=CONF_THRESHOLD, device=DEVICE, verbose=False)
    elapsed_ms = int((time.time() - begin) * 1000)
    objects = collect_objects(results[0], width, height) if results else []

    return jsonify({
        "width": width,
        "height": height,
        "elapsed_ms": elapsed_ms,
        "model": MODEL_NAME,
        "device": DEVICE,
        "objects": objects,
    })


def sample_indexes(total: int, step: int, limit: int):
    """按步长取帧号，并通过加大步长把总数压到 limit 以内"""
    if total <= 0:
        return [i * step for i in range(limit)], step
    while len(range(0, total, step)) > limit:
        step += 1
    return list(range(0, total, step)), step


@app.post("/api/detect-video")
def detect_video():
    """
    视频抽帧检测：
    1. 视频落临时文件（OpenCV 需要文件路径）
    2. 按 interval 秒取帧，最多 MAX_VIDEO_FRAMES 帧
    3. 批量推理，返回逐帧目标 + 每帧缩略图（base64）
    """
    if MODEL is None:
        return jsonify({"error": "模型未加载，请检查 models 目录"}), 503

    file = request.files.get("file")
    if file is None:
        return jsonify({"error": "缺少视频文件（form-data 字段名 file）"}), 400
    raw = file.read()
    if not raw:
        return jsonify({"error": "视频内容为空"}), 400

    try:
        limit = int(request.form.get("frames", 8))
    except (TypeError, ValueError):
        limit = 8
    limit = max(2, min(MAX_VIDEO_FRAMES, limit))

    try:
        interval = float(request.form.get("interval", 1.0))
    except (TypeError, ValueError):
        interval = 1.0
    interval = max(0.2, min(10.0, interval))

    import cv2

    suffix = os.path.splitext(file.filename or "video.mp4")[1] or ".mp4"
    tmp = tempfile.NamedTemporaryFile(prefix="adap-", suffix=suffix, delete=False)
    try:
        tmp.write(raw)
        tmp.close()

        cap = cv2.VideoCapture(tmp.name)
        if not cap.isOpened():
            return jsonify({"error": "视频解码失败，请上传 mp4 / mov / avi 等常见格式"}), 400
        try:
            fps = float(cap.get(cv2.CAP_PROP_FPS) or 0)
            if fps <= 0 or fps > 240:
                fps = 25.0
            total = int(cap.get(cv2.CAP_PROP_FRAME_COUNT) or 0)
            duration_ms = int(total / fps * 1000) if total > 0 else 0
            indexes, step = sample_indexes(total, max(1, int(round(fps * interval))), limit)
            wanted = set(indexes)

            frames, metas = [], []
            index = 0
            while True:
                ok, frame = cap.read()
                if not ok:
                    break
                if index in wanted:
                    metas.append((index, frame))
                index += 1
                if total > 0 and index >= total:
                    break
        finally:
            cap.release()

        if not metas:
            return jsonify({"error": "未能从视频中抽取到有效画面，请换一段车载视角视频"}), 400

        images = [frame for _, frame in metas]
        height, width = images[0].shape[:2]
        begin = time.time()
        # 批量推理：一次把抽出来的帧全部喂给模型，比逐帧调用快不少
        results = MODEL.predict(images, imgsz=640, conf=CONF_THRESHOLD, device=DEVICE, verbose=False)
        elapsed_ms = int((time.time() - begin) * 1000)

        for (frame_index, frame), result in zip(metas, results):
            frame_h, frame_w = frame.shape[:2]
            frames.append({
                "index": frame_index,
                "time_ms": int(frame_index / fps * 1000),
                "width": frame_w,
                "height": frame_h,
                "objects": collect_objects(result, frame_w, frame_h),
                "image": encode_thumb(frame),
            })

        return jsonify({
            "fps": round(fps, 2),
            "total_frames": total,
            "duration_ms": duration_ms,
            "width": width,
            "height": height,
            "interval_s": interval,
            "step": step,
            "sampled": len(frames),
            "elapsed_ms": elapsed_ms,
            "model": MODEL_NAME,
            "device": DEVICE,
            "frames": frames,
        })
    finally:
        try:
            os.unlink(tmp.name)
        except OSError:
            pass


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=5001)
    parser.add_argument("--model", default="models/yolov8n.pt")
    parser.add_argument("--device", default="auto", help="auto / mps / cpu / cuda:0")
    args = parser.parse_args()

    device = args.device
    if device == "auto":
        try:
            import torch

            device = "mps" if torch.backends.mps.is_available() else (
                "cuda:0" if torch.cuda.is_available() else "cpu")
        except Exception:
            device = "cpu"

    load_model(args.model, device)
    app.run(host=args.host, port=args.port, threaded=True)
