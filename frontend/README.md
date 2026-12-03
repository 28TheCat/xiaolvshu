# 前端来源与使用

本目录完整引入 [XiaoShiLiu](https://github.com/ZTMYO/XiaoShiLiu) 的 `vue3-project`，上游提交 `c2c50bc2fc5cf7ceafd12fd0956fff65307a13c3`。上游许可证为 AGPL-3.0，见本目录 LICENSE。请同时遵循上游项目的版权声明。

```bash
npm ci
npm run dev
npm run build
```

接口保留上游实现：开发服务器默认将 `/api` 代理到 `http://localhost:3001`，接口与当前 Java 后端不兼容，登录及笔记等功能需要后续适配。配置见 `vite.config.js` 和 `src/config/api.js`。
