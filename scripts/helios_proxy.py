#!/usr/bin/env python3
import os
import select
import socket
import sys

def main():
    host = sys.argv[1] if len(sys.argv) > 1 else 'helios.se.ifmo.ru'
    port = int(sys.argv[2]) if len(sys.argv) > 2 else 2222

    sock = None
    for sport in range(5900, 5921):
        try:
            s = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
            s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            s.bind(('0.0.0.0', sport))
            s.connect((host, port))
            sock = s
            break
        except OSError:
            if s:
                s.close()
            continue

    if not sock:
        sys.stderr.write("Failed to bind to any port in range 5900-5920\n")
        sys.exit(1)

    try:
        while True:
            r, _, _ = select.select([sys.stdin.fileno(), sock.fileno()], [], [])
            if sys.stdin.fileno() in r:
                data = os.read(sys.stdin.fileno(), 4096)
                if not data:
                    break
                sock.sendall(data)
            if sock.fileno() in r:
                data = sock.recv(4096)
                if not data:
                    break
                os.write(sys.stdout.fileno(), data)
    finally:
        sock.close()

if __name__ == '__main__':
    main()
