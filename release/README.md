# 通用财务 安装包打包说明

## 文件
- `make_release.py`：打包脚本，生成 `<ROOT>\\release\\TongYongCaiWu` 目录和 `TongYongCaiWu.zip`
- `bat_templates.py`：安装包里 `1-install.bat`、`2-start.bat`、`3-stop.bat` 的内容（只用英文，避免 cmd 乱码）
- `clean-yudao*.sql`：清除演示数据和芋道痕迹的 SQL，导出初始数据前在数据库上执行

## 打包步骤（ROOT 默认 D:\\MyProjects）
1. 编译后端：`mvn -s tools\\maven-settings.xml -pl yudao-server -am -Dmaven.test.skip=true clean package`
2. 编译前端：在 yudao-ui-admin-vue3 下 `pnpm build:prod`（输出 dist-prod）
3. 在要打包的数据库上依次执行 `clean-yudao.sql`、`clean-yudao-2.sql`、`clean-yudao-3.sql`
4. 导出初始数据到 `<ROOT>\\downloads\\fms-db.sql`：
   `mysqldump -uroot -p --default-character-set=utf8mb4 --single-transaction --routines --databases ruoyi-vue-pro > downloads\\fms-db.sql`
5. 确认 `<ROOT>\\downloads\\nginx.zip` 存在（nginx Windows 版）
6. 运行：`python release\\make_release.py D:\\MyProjects`

运行环境从 `<ROOT>\\tools`（jdk17、mysql、redis）复制，打包结果约 460 MB。
