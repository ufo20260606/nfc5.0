# 可乐NFC工具箱 v1.2

仅 NFC 功能的独立 Android 应用：左侧抽屉分类、NFC 读取、NDEF URL / 包名提取、页面唤起、本地收藏、HCE 固定 AID 测试。

## GitHub 自动构建
解压 ZIP 后**上传其中全部文件到仓库根目录**，保留 `.github/workflows/android.yml` 隐藏目录。推送到 `main` 后自动运行 GitHub Actions，也支持手动运行。Artifacts 保留 1 天，生成 `可乐NFC工具箱-YYYYMMDD.apk`。

## 说明
使用 Android Intent 触发 NDEF 页面唤起，不是实体 NFC 卡复制。HCE 仅为自定义测试 AID，不支持任意 UID 或加密凭据模拟。仅在拥有授权的标签与应用中使用。

本环境未进行 Android 实机编译；请以 GitHub Actions 实际构建为准。
