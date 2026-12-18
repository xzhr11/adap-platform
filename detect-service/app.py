"""
电动车辅助驾驶感知与预警平台 —— 目标检测服务（YOLOv8 + Flask）

职责：只做“图像 -> 目标框”这一件事，业务逻辑全部由 Spring Boot 承担。
启动：python app.py --port 5001
接口：
  GET  /health       服务与模型状态
  POST /api/detect   form-data(file=图片) -> 目标列表
"""
import argparse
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

    objects = []
    for result in results:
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
    return jsonify({
        "width": width,
        "height": height,
        "elapsed_ms": elapsed_ms,
        "model": MODEL_NAME,
        "device": DEVICE,
        "objects": objects,
    })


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
