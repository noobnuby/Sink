<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/banner-dark.png">
    <img src="docs/images/banner-light.png" alt="Sink: 지금 못 읽는 글, 공유 한 번으로 저장해 두세요">
  </picture>
</p>

<h1 align="center">Sink</h1>

<p align="center">
  지금 읽을 시간이 없는 글을 저장해 두고 나중에 다시 보는 안드로이드 앱입니다.<br>
  다른 앱의 공유 메뉴에서 Sink를 고르면 링크가 저장됩니다.
</p>

<p align="center">
  <a href="https://github.com/noobnuby/Sink/releases/latest"><img src="https://img.shields.io/github/v/release/noobnuby/Sink?label=%EC%B5%9C%EC%8B%A0%20%EB%B2%84%EC%A0%84&color=16161A" alt="최신 버전"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 이상">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin, Jetpack Compose">
</p>

## 화면

| 안 읽음 | 읽음 (어두운 테마) | 설정 |
| :---: | :---: | :---: |
| <img src="docs/images/list.png" width="250" alt="안 읽은 글 카드 목록"> | <img src="docs/images/read.png" width="250" alt="어두운 테마의 읽은 글 목록"> | <img src="docs/images/settings.png" width="250" alt="알림과 화면 테마 설정"> |

## 기능

- **공유로 저장:** 앱을 열지 않아도 링크가 바로 저장됩니다. 인터넷이 없어도 저장되고, 제목과 이미지는 연결되면 채워집니다.
- **카드 목록:** 글의 대표 이미지와 제목을 카드로 보여줍니다. 누르면 원래 페이지가 열립니다.
- **읽음 표시:** 카드의 동그라미를 누르면 읽음으로 옮겨집니다. 길게 누르면 삭제할 수 있고, 둘 다 바로 되돌릴 수 있습니다.
- **매일 알림:** 안 읽은 글이 있으면 정한 시간에 알려줍니다. 기본은 오후 9시이고, 설정에서 바꾸거나 끌 수 있습니다.
- **화면 테마:** 기기 설정, 밝게, 어둡게 중에서 고릅니다.

로그인이나 서버는 없습니다. 저장한 링크는 폰 안에만 있으므로 **앱을 지우면 함께 사라집니다.**

## 설치

Android 8.0 이상이 필요합니다.

1. [최신 릴리즈](https://github.com/noobnuby/Sink/releases/latest)에서 APK를 받습니다.
2. 받은 파일을 열어 설치합니다. 출처를 알 수 없는 앱이라는 안내가 나오면 설치를 허용합니다.

업데이트할 때는 기존 앱을 지우지 말고 그 위에 설치하세요. 저장한 링크가 그대로 남습니다.

## 빌드

Kotlin과 Jetpack Compose로 만들었습니다. JDK 21 이상과 Android SDK 37.1이 필요합니다.

```sh
./gradlew installDebug        # 연결된 폰에 디버그 버전 설치
./gradlew testDebugUnitTest   # 테스트
./gradlew assembleRelease     # 릴리즈 APK
```

릴리즈 APK는 `~/.android-keys/sink/keystore.properties`에 서명 키 정보가 있을 때만 서명됩니다. 직접 빌드한 앱은 서명이 달라서 릴리즈에서 받은 앱 위에 설치할 수 없습니다.

---

<sub>화면 속 우주 사진은 NASA 등이 공개한 퍼블릭 도메인 이미지입니다.</sub>
