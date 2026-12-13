"""python run.py /// Listens on 127.0.0.1:5000. The Android emulator reaches this as http://10.0.2.2:5000."""

from waitress import serve

from app import create_app

app = create_app()

if __name__ == "__main__":
    print("Inventory API on http://127.0.0.1:5000/api/v1/health")
    serve(app, host="127.0.0.1", port=5000)