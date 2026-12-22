# 眼保健操节拍播放器

跟着动作图和中文数拍做眼保健操。动作编排主要参考**小地雷冬瓜关于干眼症与眼部不适的眼保健操教学**。

| 版本 | 下载 | 使用方式 |
| --- | --- | --- |
| Android 8.0 及以上 | [下载安装包 APK](https://github.com/zolicat/eye-exercise-offline/releases/download/android-v1.0.0/EyeExercise-1.0.0.apk) · [发布说明和校验文件](https://github.com/zolicat/eye-exercise-offline/releases/tag/android-v1.0.0) | 在手机上打开 APK 安装，支持锁屏跟练。 |
| 离线网页版 | [下载网页版 ZIP](https://github.com/zolicat/eye-exercise-offline/releases/download/v1.0.0/eye-exercise-offline-v4.zip) · [发布说明](https://github.com/zolicat/eye-exercise-offline/releases/tag/v1.0.0) | 完整解压后双击 `index.html`，无需联网。 |

## Android 版

跟着中文口令完成 12 段练习。可调节速度、每节八拍数和人声音量，也可以选用手机里的音乐和背景图片。离开应用后可通过系统媒体控件暂停、继续或切换动作。

<p>
  <img src="android/screens/home.jpg" width="29%" alt="跟练主界面">
  <img src="android/screens/backview.jpg" width="29%" alt="背面动作提示">
  <img src="android/screens/options.jpg" width="29%" alt="播放设置">
</p>

[使用和构建说明](android/README.md) · [模拟器测试记录](android/TESTS.md)

## 离线网页版

![眼保健操节拍播放器的实际页面](preview.png)

| 可以调整 | 在哪里改 |
| --- | --- |
| 背景音乐 | 播放器不附带音乐。自行下载喜欢的音乐文件（推荐 MP3），在「选择 / 更换音乐」中选入。再次选文件即可换曲，「移除音乐」不会删除电脑上的原文件。音乐和人声可以分别调音量。 |
| 背景图片 | 在「选择 / 更换背景图片」中选一张本地 JPG、PNG 或 WebP。只会更换页面背景，不改变动作图；点「恢复默认背景」即可换回竹林。 |
| 每节八拍数 | 展开「每节八拍数」，分别填写各节的组数。例如填 4 就是 4 个八拍，共 32 拍。点「恢复默认八拍数」可还原。 |

自选素材和设置保存在当前浏览器，不会上传。换电脑后需重新选择。

## 许可

代码与 OpenAI 生成的图片采用 MIT 许可；预录 Qwen 人声不属于 MIT 授权范围，详见[素材说明](ASSETS.md)。
