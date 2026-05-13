const express = require('express');
const { exec } = require('child_process');
const cors = require('cors');
const path = require('path');

const app = express();
const port = 3000;
const ROOT_DIR = __dirname;
const CONTAINER_NAME_PATTERN = /^[a-zA-Z0-9][a-zA-Z0-9_.-]+$/;

app.use(cors());
app.use(express.json());

function runCommand(command, res, options = {}) {
  exec(command, { cwd: ROOT_DIR, ...options }, (error, stdout, stderr) => {
    if (error) {
      res.status(500).json({
        isSuccess: 0,
        status: 500,
        message: stderr || error.message || '命令执行失败',
        data: null,
      });
      return;
    }

    res.json({
      isSuccess: 1,
      status: 200,
      message: 'success',
      data: {
        stdout: stdout.trim(),
        stderr: stderr.trim(),
      },
    });
  });
}

function validateContainerName(containerName) {
  return CONTAINER_NAME_PATTERN.test(String(containerName || '').trim());
}

function quotedWorkdir(relativeDir) {
  return `"${path.join(ROOT_DIR, relativeDir)}"`;
}

function startComposeLab(relativeComposePath, url, res) {
  exec(`docker compose -f ${quotedWorkdir(relativeComposePath)} up -d`, { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(500).json({
        isSuccess: 0,
        status: 500,
        message: stderr || '启动实验容器失败',
        data: null,
      });
      return;
    }

    res.json({
      isSuccess: 1,
      status: 200,
      message: '启动实验容器成功',
      data: {
        url,
        stdout: stdout.trim(),
        stderr: stderr.trim(),
      },
    });
  });
}

app.get('/health', (_req, res) => {
  res.json({ status: 'ok', message: 'Docker API服务器正常运行' });
});

app.get('/api/docker/status', (_req, res) => {
  exec('docker ps -a --format "{{.Names}},{{.Status}},{{.Ports}}"', { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(500).json({
        isSuccess: 0,
        status: 500,
        message: stderr || '获取容器状态失败',
        data: null,
      });
      return;
    }

    const containers = stdout.trim()
      ? stdout.trim().split('\n').map((line) => {
          const [name, status, ports] = line.split(',');
          return { name, status, ports };
        })
      : [];

    res.json({
      isSuccess: 1,
      status: 200,
      message: '获取容器状态成功',
      data: containers,
    });
  });
});

app.post('/api/docker/start-sqli', (_req, res) => {
  startComposeLab('sqli-lab\\docker-compose.yml', 'http://localhost:8091/index.php', res);
});

app.post('/api/docker/start-xss', (_req, res) => {
  startComposeLab('xss-lab\\docker-compose.yml', 'http://localhost:8092/index.php', res);
});

app.post('/api/docker/start-csrf', (_req, res) => {
  startComposeLab('csrf-lab\\docker-compose.yml', 'http://localhost:8093/index.php', res);
});

app.post('/api/docker/start-cmd', (_req, res) => {
  startComposeLab('command-inject\\docker-compose.yml', 'http://localhost:8090/index.php', res);
});

app.post('/api/docker/start-upload', (_req, res) => {
  startComposeLab('file-upload-lab\\docker-compose.yml', 'http://localhost:8094/index.php', res);
});

app.post('/api/docker/start-dir', (_req, res) => {
  startComposeLab('directory-traversal-lab\\docker-compose.yml', 'http://localhost:8095/index.php', res);
});

app.post('/api/docker/start-sec-code', (_req, res) => {
  exec('docker run -d --name sec-code-container -p 8080:80 gsycl2004/sec-code', { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(500).json({
        isSuccess: 0,
        status: 500,
        message: stderr || '启动安全代码容器失败',
        data: null,
      });
      return;
    }

    res.json({
      isSuccess: 1,
      status: 200,
      message: '启动安全代码容器成功',
      data: {
        url: 'http://localhost:8080',
        stdout: stdout.trim(),
        stderr: stderr.trim(),
      },
    });
  });
});

app.post('/api/docker/stop-all', (_req, res) => {
  runCommand('.\\stop-all-services.bat', res, { shell: true });
});

app.get('/api/docker/list', (_req, res) => {
  exec('docker ps -a --format "{{.Names}},{{.Status}}"', { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(500).json({ success: false, error: stderr || '获取容器列表失败' });
      return;
    }

    const containers = stdout.trim()
      ? stdout.trim().split('\n').map((line) => {
          const [name, status] = line.split(',');
          return { name, status };
        })
      : [];

    res.json({ success: true, data: containers });
  });
});

app.get('/api/docker/containers', (req, res) => {
  const containerName = String(req.query.name || '').trim();
  if (!containerName) {
    exec('docker ps -a --format "{{.Names}},{{.Status}}"', { cwd: ROOT_DIR }, (error, stdout, stderr) => {
      if (error) {
        res.status(500).json({ success: false, error: stderr || '获取容器列表失败' });
        return;
      }

      const containers = stdout.trim()
        ? stdout.trim().split('\n').map((line) => {
            const [name, status] = line.split(',');
            return { name, status };
          })
        : [];

      res.json({ success: true, data: containers });
    });
    return;
  }

  if (!validateContainerName(containerName)) {
    res.status(400).json({ success: false, error: '非法容器名称' });
    return;
  }

  exec(`docker inspect --format "{{.Name}},{{.State.Status}},{{.State.StartedAt}}" ${containerName}`, { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(404).json({ success: false, error: stderr || `容器 '${containerName}' 不存在` });
      return;
    }

    const [name, status, startedAt] = stdout.trim().split(',');
    res.json({
      success: true,
      data: {
        name: String(name || '').replace(/^\//, ''),
        status,
        started_at: startedAt,
      },
    });
  });
});

app.get('/api/docker/logs/:container_name', (req, res) => {
  const containerName = String(req.params.container_name || '').trim();
  const tail = Number(req.query.tail || 100);

  if (!validateContainerName(containerName)) {
    res.status(400).json({ success: false, error: '非法容器名称' });
    return;
  }

  exec(`docker logs --tail ${Number.isFinite(tail) ? tail : 100} ${containerName}`, { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(404).json({ success: false, error: stderr || `容器 '${containerName}' 不存在或未运行` });
      return;
    }

    res.json({ success: true, container: containerName, logs: `${stdout}${stderr}` });
  });
});

app.post('/api/docker/exec/:container_name', (req, res) => {
  const containerName = String(req.params.container_name || '').trim();
  const command = String(req.body.command || '').trim();

  if (!validateContainerName(containerName)) {
    res.status(400).json({ success: false, error: '非法容器名称' });
    return;
  }

  if (!command) {
    res.status(400).json({ success: false, error: '缺少 command 参数' });
    return;
  }

  exec(`docker exec ${containerName} ${command}`, { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(500).json({ success: false, error: stderr || error.message });
      return;
    }

    res.json({
      success: true,
      container: containerName,
      command,
      exit_code: 0,
      output: `${stdout}${stderr}`,
    });
  });
});

app.post('/api/docker/stop/:container_name', (req, res) => {
  const containerName = String(req.params.container_name || '').trim();
  if (!validateContainerName(containerName)) {
    res.status(400).json({ success: false, error: '非法容器名称' });
    return;
  }

  exec(`docker stop ${containerName}`, { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(500).json({ success: false, error: stderr || error.message });
      return;
    }

    res.json({ success: true, message: `容器 '${containerName}' 已停止`, data: stdout.trim() });
  });
});

app.post('/api/docker/start/:container_name', (req, res) => {
  const containerName = String(req.params.container_name || '').trim();
  if (!validateContainerName(containerName)) {
    res.status(400).json({ success: false, error: '非法容器名称' });
    return;
  }

  exec(`docker start ${containerName}`, { cwd: ROOT_DIR }, (error, stdout, stderr) => {
    if (error) {
      res.status(500).json({ success: false, error: stderr || error.message });
      return;
    }

    res.json({ success: true, message: `容器 '${containerName}' 已启动`, data: stdout.trim() });
  });
});

app.listen(port, () => {
  console.log(`Docker API服务器运行在 http://localhost:${port}`);
});
