"""
演示数据初始化脚本（可选）
按顺序调用平台真实接口，上传多张道路图片并处置部分预警，
用于快速生成工作台/统计报表的演示数据，不会绕过任何业务逻辑。

用法：
    python tools/seed_demo_data.py --images ./samples --base http://127.0.0.1:8080 \
        --username admin --password 123456
"""
import argparse
import json
import mimetypes
import os
import urllib.request
import uuid


def post_json(url, payload, token=None):
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(url, data=data, method="POST")
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req) as resp:
        return json.loads(resp.read().decode("utf-8"))


def post_multipart(url, fields, file_path, token):
    boundary = "----adap" + uuid.uuid4().hex
    body = b""
    for key, value in fields.items():
        body += f"--{boundary}\r\n".encode()
        body += f'Content-Disposition: form-data; name="{key}"\r\n\r\n'.encode()
        body += f"{value}\r\n".encode()

    filename = os.path.basename(file_path)
    mime = mimetypes.guess_type(filename)[0] or "image/jpeg"
    body += f"--{boundary}\r\n".encode()
    body += f'Content-Disposition: form-data; name="file"; filename="{filename}"\r\n'.encode()
    body += f"Content-Type: {mime}\r\n\r\n".encode()
    with open(file_path, "rb") as fp:
        body += fp.read()
    body += f"\r\n--{boundary}--\r\n".encode()

    req = urllib.request.Request(url, data=body, method="POST")
    req.add_header("Content-Type", f"multipart/form-data; boundary={boundary}")
    req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req, timeout=120) as resp:
        return json.loads(resp.read().decode("utf-8"))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", default="http://127.0.0.1:8080")
    parser.add_argument("--images", default="./samples")
    parser.add_argument("--username", default="admin")
    parser.add_argument("--password", default="123456")
    args = parser.parse_args()

    login = post_json(args.base + "/api/auth/login",
                      {"username": args.username, "password": args.password})
    token = login["data"]["token"]

    # 每张图片使用不同的车辆与速度，让统计图表有可对比的数据
    plans = [
        ("dash_pAUd7Ti5fs.jpg", 1, 30),
        ("dash_6PdLNUwpVW.jpg", 1, 20),
        ("dash_EUkH3OdHk4.jpg", 1, 40),
        ("dash_yYJCTJ66Jc.jpg", 2, 25),
        ("dash_rI0WsEBfM3.jpg", 2, 35),
        ("9UCuKFgQVa.jpg", 2, 15),
        ("HslncY6xHp.jpg", 3, 20),
        ("ZaFFX2dWrs.jpg", 3, 10),
    ]

    created = []
    for name, vehicle_id, speed in plans:
        path = os.path.join(args.images, name)
        if not os.path.exists(path):
            print("跳过（文件不存在）:", path)
            continue
        result = post_multipart(
            args.base + "/api/detection/upload",
            {"vehicleId": vehicle_id, "ownSpeed": speed},
            path, token
        )
        if result.get("code") != 0:
            print("检测失败:", name, result.get("msg"))
            continue
        task = result["data"]["task"]
        created.append(task["id"])
        print(f"任务 #{task['id']} {name} 目标 {task['objectCount']} 风险 {task['riskLevel']}")

    # 处置前两条预警，便于展示“已处置/待处置”两种状态
    warnings = []
    url = args.base + "/api/warnings?page=1&size=20&handled=0"
    req = urllib.request.Request(url)
    req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req) as resp:
        warnings = json.loads(resp.read().decode("utf-8"))["data"]["list"]

    for warning in warnings[:3]:
        post_json(args.base + f"/api/warnings/{warning['id']}/handle",
                  {"remark": "已通知驾驶员减速，并现场确认通行安全"}, token)
    print("已处置预警数量:", min(3, len(warnings)))
    print("完成任务:", created)


if __name__ == "__main__":
    main()
