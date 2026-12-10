# huawei-location-uploader

极简 Android 位置定时上传 App，专为华为 P70 优化。

## 功能
- 前台服务保活
- GPS + 网络定位
- 自定义上传间隔（分钟）
- 自定义免打扰时间窗口
- POST JSON 到自有服务器
- 开机自启

## 配置

打开 App 后点击「设置」：
- **服务器地址**：默认 `http://124.222.91.138:8080/api/location`
- **上传间隔**：默认 10 分钟，可自定义
- **免打扰开始/结束**：默认 23:00 - 08:00

## 华为手机设置

1. 长按 App -> 锁定最近任务
2. 设置 -> 电池 -> 应用启动 -> 本 App -> 允许后台活动
3. 设置 -> 电池 -> 更多电池设置 -> 应用启动管理 -> 关闭自动管理
4. 开发者选项 -> 允许后台定位
5. App 内点击「申请忽略电池优化」

## 编译

GitHub Actions 自动编译，Push 到 main 后下载 APK。

本地编译：
```bash
git clone https://github.com/shqpyy/huawei-location-uploader.git
cd huawei-location-uploader
./gradlew assembleDebug
```

## Payload 格式

```json
{
  "lat": 31.23,
  "lon": 121.47,
  "accuracy_m": 12.5,
  "source": "gps",
  "timestamp": 1702222222000
}
```
