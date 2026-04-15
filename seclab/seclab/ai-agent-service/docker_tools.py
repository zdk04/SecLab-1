"""
Docker SDK 工具模块
提供对靶场容器的状态查询、日志读取、指令执行、容器停止功能

【容器命名规则说明】
Docker Compose 未指定 container_name 时，自动生成规则为：
  <目录名>-<服务名>-<序号>
例如：sqli-lab 目录下的 web 服务 → sqli-lab-web-1
      sqli-lab 目录下的 db  服务 → sqli-lab-db-1

因此调用本模块时，container_name 应使用完整名称，如 sqli-lab-web-1
"""
import docker
from docker.errors import NotFound, APIError
from typing import Optional
from config import ALLOWED_CONTAINER_PREFIXES, MAX_LOG_LINES

# 延迟初始化，避免启动时 Docker 未就绪导致崩溃
_client = None


def get_client() -> docker.DockerClient:
    global _client
    if _client is None:
        _client = docker.from_env()
    return _client


def _is_allowed(name: str) -> bool:
    """安全白名单校验：只允许操作靶场相关容器"""
    lower = name.lower()
    return any(lower.startswith(prefix) or prefix in lower
               for prefix in ALLOWED_CONTAINER_PREFIXES)


def get_container_status(container_name: Optional[str] = None) -> dict:
    """
    获取容器状态。
    - container_name 为 None 时返回所有靶场容器列表
    - 指定名称时返回单个容器详情（同样经过白名单校验）

    注意：sqli-lab 的 web 服务实际容器名为 sqli-lab-web-1
    """
    try:
        client = get_client()
        if container_name:
            # 修复 Bug 3：指定容器名时也必须经过白名单校验
            if not _is_allowed(container_name):
                return {"success": False, "error": f"不允许访问容器 '{container_name}'"}
            try:
                c = client.containers.get(container_name)
                return {
                    "success": True,
                    "data": {
                        "name": c.name,
                        "status": c.status,
                        "image": c.image.tags[0] if c.image.tags else str(c.image.id)[:12],
                        "ports": c.ports,
                        "started_at": c.attrs.get("State", {}).get("StartedAt", ""),
                    }
                }
            except NotFound:
                return {"success": False, "error": f"容器 '{container_name}' 不存在"}
        else:
            containers = client.containers.list(all=True)
            result = []
            for c in containers:
                if _is_allowed(c.name):
                    result.append({
                        "name": c.name,
                        "status": c.status,
                        "image": c.image.tags[0] if c.image.tags else str(c.image.id)[:12],
                        "ports": c.ports,
                    })
            return {"success": True, "data": result}
    except Exception as e:
        return {"success": False, "error": str(e)}


def get_container_logs(container_name: str, tail: int = 100) -> dict:
    """获取容器最近 N 行日志"""
    if not _is_allowed(container_name):
        return {"success": False, "error": "不允许访问该容器"}
    tail = min(tail, MAX_LOG_LINES)
    try:
        client = get_client()
        c = client.containers.get(container_name)
        logs = c.logs(tail=tail, timestamps=True).decode("utf-8", errors="replace")
        return {"success": True, "container": container_name, "logs": logs}
    except NotFound:
        return {"success": False, "error": f"容器 '{container_name}' 不存在"}
    except Exception as e:
        return {"success": False, "error": str(e)}


def exec_in_container(container_name: str, command: str) -> dict:
    """在容器内执行命令（仅限运行中的容器）"""
    if not _is_allowed(container_name):
        return {"success": False, "error": "不允许操作该容器"}
    try:
        client = get_client()
        c = client.containers.get(container_name)
        if c.status != "running":
            return {"success": False, "error": f"容器 '{container_name}' 当前未运行（状态: {c.status}）"}
        exit_code, output = c.exec_run(command, demux=False)
        return {
            "success": True,
            "container": container_name,
            "command": command,
            "exit_code": exit_code,
            "output": output.decode("utf-8", errors="replace") if output else ""
        }
    except NotFound:
        return {"success": False, "error": f"容器 '{container_name}' 不存在"}
    except APIError as e:
        return {"success": False, "error": str(e)}


def stop_container(container_name: str, timeout: int = 10) -> dict:
    """停止指定容器"""
    if not _is_allowed(container_name):
        return {"success": False, "error": "不允许停止该容器"}
    try:
        client = get_client()
        c = client.containers.get(container_name)
        c.stop(timeout=timeout)
        return {"success": True, "message": f"容器 '{container_name}' 已停止"}
    except NotFound:
        return {"success": False, "error": f"容器 '{container_name}' 不存在"}
    except Exception as e:
        return {"success": False, "error": str(e)}


def list_containers() -> dict:
    """获取所有靶场容器的简要列表（经白名单过滤）"""
    try:
        client = get_client()
        containers = client.containers.list(all=True)
        data = [
            {"name": c.name, "status": c.status}
            for c in containers
            if _is_allowed(c.name)
        ]
        return {"success": True, "data": data}
    except Exception as e:
        return {"success": False, "error": str(e)}


def start_container(container_name: str) -> dict:
    """启动指定容器（经白名单校验）"""
    if not _is_allowed(container_name):
        return {"success": False, "error": f"不允许启动容器 '{container_name}'"}
    try:
        client = get_client()
        c = client.containers.get(container_name)
        c.start()
        return {"success": True, "message": f"容器 '{container_name}' 已启动"}
    except NotFound:
        return {"success": False, "error": f"容器 '{container_name}' 不存在"}
    except Exception as e:
        return {"success": False, "error": str(e)}

