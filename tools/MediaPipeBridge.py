"""
LokiVR tracking bridge (optional, runs OUTSIDE Minecraft).

Reads poses from a MediaPipe Pose + Hands pipeline and pushes them to the mod as
JSON frames over a WebSocket (config: tracking.transport = "websocket").

    pip install mediapipe opencv-python websockets
    python tools/MediaPipeBridge.py --url ws://127.0.0.1:8765/lokivr

The mod listens on the URL from config.json. Joint order matches
dev.lokivr.tracking.TrackingFrame (33 joints, MediaPipe POSE_CONNECTIONS order).
"""
from __future__ import annotations

import argparse
import asyncio
import json
import time

try:
    import cv2
    import mediapipe as mp
    import websockets
except ImportError:  # pragma: no cover - optional tooling
    cv2 = mp = websockets = None


def frame_to_json(seq: int, pose, hands, width: int, height: int) -> str:
    """Converts MediaPipe results to the LokiVR JSON frame (metres, y up)."""
    joints = []
    if pose is not None and pose.pose_landmarks:
        for lm in pose.pose_landmarks.landmark:
            # MediaPipe is normalised 0..1 with y down; convert to metres, y up.
            joints.append([(lm.x - 0.5) * 2.0, (1.0 - lm.y) * 2.0, lm.z * 2.0])
    while len(joints) < 33:
        joints.append([0.0, 0.0, 0.0])

    def hand(points):
        if points is None:
            return [0.0, 0.0, 0.0]
        wrist = points.landmark[0]
        return [(wrist.x - 0.5) * 2.0, (1.0 - wrist.y) * 2.0, wrist.z * 2.0]

    return json.dumps({
        "seq": seq,
        "ts": int(time.time() * 1000),
        "joints": joints,
        "left": hand(hands.left_hand_landmarks if hands else None),
        "right": hand(hands.right_hand_landmarks if hands else None),
        "head": joints[0],
        "yaw": 0.0,
        "pitch": 0.0,
        "lgrip": False,
        "rgrip": False,
    })


async def run(url: str, camera: int) -> None:
    if websockets is None:
        raise SystemExit("pip install mediapipe opencv-python websockets")

    pose = mp.solutions.pose.Pose(model_complexity=1, min_detection_confidence=0.5)
    hands = mp.solutions.hands.Hands(max_num_hands=2, min_detection_confidence=0.5)
    cap = cv2.VideoCapture(camera)

    async with websockets.connect(url, max_size=2 ** 20) as ws:
        seq = 0
        while True:
            ok, img = cap.read()
            if not ok:
                await asyncio.sleep(0.05)
                continue
            rgb = cv2.cvtColor(img, cv2.COLOR_BGR2RGB)
            p = pose.process(rgb)
            h = hands.process(rgb)
            await ws.send(frame_to_json(seq, p, h, img.shape[1], img.shape[0]))
            seq += 1
            await asyncio.sleep(1 / 60)


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--url", default="ws://127.0.0.1:8765/lokivr")
    ap.add_argument("--camera", type=int, default=0)
    args = ap.parse_args()
    asyncio.run(run(args.url, args.camera))
