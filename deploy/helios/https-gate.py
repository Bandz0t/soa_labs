#!/usr/bin/env python3
"""Шлюз HTTPS для ЛР №2: один публичный порт - и HTTPS, и перенаправление с HTTP.

Tomcat и Payara не умеют принимать на одном порту и TLS, и обычный HTTP: на запрос
http://host:40917/ Tomcat отвечает 400, а Payara закрывает соединение. Шлюз слушает
публичные порты и смотрит на первый байт соединения:
  * 0x16 (TLS ClientHello) - соединение без расшифровки передаётся серверу приложений
    на внутренний порт 127.0.0.1 (TLS по-прежнему завершает сам Tomcat/Payara);
  * иначе это открытый HTTP: шлюз читает заголовки и отвечает 302 на https://<host>:<порт><путь>,
    данные приложений по HTTP не отдаются.

Порты задаются аргументами вида  LISTEN_PORT:HTTPS_PORT[:BACKEND_PORT]
  40917:40917:40919  - HTTPS-порт: TLS -> 127.0.0.1:40919, HTTP -> 302 на https://host:40917
  40918:40917        - HTTP-порт:  только 302 на https://host:40917

Только стандартная библиотека Python 3.8+.
"""
import asyncio
import re
import sys

BIND = "0.0.0.0"
DEFAULT_HOST = "helios.cs.ifmo.ru"
MAX_CONNECTIONS = 256
FIRST_BYTE_TIMEOUT = 15
HEADER_TIMEOUT = 10
MAX_HEADER = 16 * 1024
HOST_RE = re.compile(r"^(?:[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)*|\[[0-9A-Fa-f:.]+\])$")
TARGET_RE = re.compile(r"^/[\x21-\x7e]*$")

slots = None


def log(msg):
    print(msg, file=sys.stderr, flush=True)


def redirect_location(head: bytes, https_port: int) -> str:
    lines = head.decode("latin-1").split("\r\n")
    parts = lines[0].split(" ")
    target = parts[1] if len(parts) >= 2 and TARGET_RE.match(parts[1]) else "/"
    host = DEFAULT_HOST
    for line in lines[1:]:
        name, _, value = line.partition(":")
        if name.strip().lower() == "host":
            value = value.strip()
            if value.startswith("["):
                value = value[: value.find("]") + 1]
            else:
                value = value.rsplit(":", 1)[0] if value.count(":") == 1 else value
            if HOST_RE.match(value):
                host = value
            break
    return f"https://{host}:{https_port}{target}"


async def pipe(reader, writer):
    try:
        while True:
            data = await reader.read(65536)
            if not data:
                break
            writer.write(data)
            await writer.drain()
    except (ConnectionError, OSError):
        pass
    finally:
        try:
            writer.close()
        except Exception:
            pass


async def send_redirect(reader, writer, first: bytes, https_port: int):
    head = first
    try:
        while b"\r\n\r\n" not in head and len(head) < MAX_HEADER:
            chunk = await asyncio.wait_for(reader.read(4096), HEADER_TIMEOUT)
            if not chunk:
                break
            head += chunk
    except asyncio.TimeoutError:
        pass
    location = redirect_location(head, https_port)
    body = f'<html><body>Use HTTPS: <a href="{location}">{location}</a></body></html>\n'.encode()
    writer.write(
        b"HTTP/1.1 302 Found\r\n"
        + f"Location: {location}\r\n".encode()
        + b"Content-Type: text/html; charset=utf-8\r\n"
        + f"Content-Length: {len(body)}\r\n".encode()
        + b"Connection: close\r\n\r\n"
        + body
    )
    await writer.drain()


def make_handler(https_port: int, backend_port):
    async def handle(reader, writer):
        if slots.locked():
            writer.close()
            return
        async with slots:
            try:
                first = await asyncio.wait_for(reader.read(1), FIRST_BYTE_TIMEOUT)
                if not first:
                    return
                if first == b"\x16":
                    if backend_port is None:
                        return  # TLS на HTTP-порт: обслуживать нечем
                    b_reader, b_writer = await asyncio.open_connection("127.0.0.1", backend_port)
                    b_writer.write(first)
                    await asyncio.gather(pipe(reader, b_writer), pipe(b_reader, writer))
                else:
                    await send_redirect(reader, writer, first, https_port)
            except (asyncio.TimeoutError, ConnectionError, OSError):
                pass
            except Exception as e:  # не роняем шлюз из-за одного соединения
                log(f"error: {e!r}")
            finally:
                try:
                    writer.close()
                except Exception:
                    pass

    return handle


async def main(specs):
    global slots
    slots = asyncio.Semaphore(MAX_CONNECTIONS)
    servers = []
    for spec in specs:
        parts = [int(p) for p in spec.split(":")]
        listen, https_port = parts[0], parts[1]
        backend = parts[2] if len(parts) > 2 else None
        servers.append(await asyncio.start_server(make_handler(https_port, backend), BIND, listen))
        log(f"listen {BIND}:{listen} -> " + (f"TLS 127.0.0.1:{backend}, " if backend else "") + f"HTTP 302 https://*:{https_port}")
    await asyncio.gather(*(s.serve_forever() for s in servers))


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    try:
        asyncio.run(main(sys.argv[1:]))
    except KeyboardInterrupt:
        pass
