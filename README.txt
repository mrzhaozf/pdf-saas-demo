PDF SaaS Demo — 快速运行指南

先决条件：
- Java 17+
- Maven 3.8+
- 浏览器（前端是纯静态 HTML）

步骤：
1) 启动后端
   cd backend
   mvn spring-boot:run
   后端将监听 http://localhost:8080

2) 打开前端
   直接用浏览器打开 frontend/index.html
   在“后端地址”中填 http://localhost:8080

3) 试跑
   使用 sample/template.html 与 sample/data.csv
   点击“生成 ZIP”→ 下载 pdf-batch.zip

API（命令行示例）：
   curl -X POST http://localhost:8080/api/generate      -F template=@sample/template.html      -F data=@sample/data.csv      -o out.zip

常见问题：
- 字体显示为方框：请在服务器安装 NotoSansCJK 等中文/日文字体，或在模板中引用可用字体。
- CORS：已在后端开放（开发环境），生产请改为白名单。
- 端口占用：修改 application.properties/server.port 或关闭占用进程。
