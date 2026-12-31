"""Which replicas each gateway of an environment considers UP, for scenario.py. Runs in a container on the "edge" network:
the gateways of infra/environments have no API, but their Prometheus metrics have the result of the health checks.
GET / answers one {service: {replica: 1 or 0}} per gateway that is running."""
import json
import re
import socket
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

SERVER_UP = re.compile(r'^traefik_service_server_up\{service="([^"@]+)@[^"]*",url="([^"]+)"\} (\S+)', re.M)


def view(address: str):
    try:
        with urllib.request.urlopen(f"http://{address}:8080/metrics", timeout=1) as r:
            found = SERVER_UP.findall(r.read().decode())
    except OSError:
        return None
    services: dict = {}
    for service, url, value in found:
        services.setdefault(service, {})[url] = int(float(value))
    return services


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        try:
            gateways = sorted({a[4][0] for a in socket.getaddrinfo("tasks.gateway", 8080, socket.AF_INET)})
        except socket.gaierror:
            gateways = []
        with ThreadPoolExecutor(max(1, len(gateways))) as pool:
            body = json.dumps([v for v in pool.map(view, gateways) if v is not None]).encode()
        self.send_response(200)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args):
        pass


ThreadingHTTPServer(("", 8080), Handler).serve_forever()
