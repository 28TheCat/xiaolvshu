# 前端来源与使用

本目录完整引入 [XiaoShiLiu](https://github.com/ZTMYO/XiaoShiLiu) 的 `vue3-project`，上游提交 `c2c50bc2fc5cf7ceafd12fd0956fff65307a13c3`。上游许可证为 AGPL-3.0，见本目录 LICENSE。请同时遵循上游项目的版权声明。

```bash
npm ci
npm run dev
npm run build
```

前端使用同源 `/api`。Vite 默认转发到 `http://127.0.0.1:8081`，可通过启动进程的 `GATEWAY_SERVER` 指定其他网关地址。容器中的 Nginx 默认转发到同一网络的 `http://gateway:8081`，部署时可通过容器环境变量 `GATEWAY_SERVER` 指定实际地址。上游地址只填协议、主机和端口。

注册、登录、退出、资料和上传使用 Java 网关入口。页面中的笔记和评论等功能仍取决于相应服务是否已提供接口。
