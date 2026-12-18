"""Run Gradle in a dedicated process group, monitoring available memory."""
import fcntl
import os
from pathlib import Path
import signal
import subprocess
import sys


def available():
    free = int(Path('/proc/meminfo').read_text().split('MemAvailable:')[1].split()[0]) // 1024
    limit = Path('/sys/fs/cgroup/memory.max')
    if limit.exists() and (cap := limit.read_text().strip()).isdigit():
        used = int(limit.with_name('memory.current').read_text())
        free = min(free, (int(cap) - used) // 1048576)
    return free


def run(args):
    with open('/tmp/pingogram-colab.lock', 'a+') as lock:
        try:
            fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            if args == ['stop']:
                lock.seek(0)
                pid = int(lock.read())
                if pid > 1:
                    os.kill(pid, signal.SIGTERM)
                return 0
            sys.exit('Already building')
        if args == ['stop']:
            print('No active build')
            return 0
        stopping = False

        def stop(*_):
            nonlocal stopping
            stopping = True

        for sig in (signal.SIGINT, signal.SIGTERM, signal.SIGHUP):
            signal.signal(sig, stop)
        lock.truncate(0)
        print(os.getpid(), file=lock, flush=True)
        if available() < 1536:
            sys.exit('Less than 1536 MiB available')
        proc = subprocess.Popen(args, start_new_session=True)
        try:
            while not stopping:
                try:
                    return proc.wait(timeout=2)
                except subprocess.TimeoutExpired:
                    if available() < 1536:
                        print('Low memory: stopping Gradle', flush=True)
                        break
        finally:
            if proc.poll() is None:
                import time
                os.killpg(proc.pid, signal.SIGTERM)
                time.sleep(3)
                try:
                    os.killpg(proc.pid, signal.SIGKILL)
                except ProcessLookupError:
                    pass
                proc.wait()
        return 130


if __name__ == '__main__':
    sys.exit(run(sys.argv[1:]))
