# 本地凭据

项目的 Compose 和后端服务共用仓库根目录下的 `config/credentials.local.yml`。新检出时，从 [示例 YAML](../../config/credentials.example.yml) 复制一份到目标位置并填写。

在仓库根目录使用 `./dev.ps1 compose up -d` 启动服务。迁移前留下的 `.env` 文件可留作本地备份，项目的 Compose 配置从启动脚本接收变量。
