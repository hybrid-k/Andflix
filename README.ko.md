# Andflix

[English](README.md) | 한국어

L1이 아닌 안드로이드 기기에서 하나의 앱만으로 넷플릭스를 FHD로 즐길 수 있습니다.
또한 광고형 스탠다드 요금제에서 광고를 차단해줍니다.

## 설치

ARM64, 안드로이드 8 이상, 빈 공간 2.5GB가 필요합니다. 설치한 뒤에는 약 1.5GB를 씁니다.

1. [릴리스 페이지](https://github.com/hybrid-k/Andflix/releases)에서 APK를 받아 설치합니다.
   Google Play 프로텍트에 **안전하지 않은 앱 차단됨**이 뜨면 **세부정보 더보기**를 펼쳐 **무시하고 설치하기**를 누릅니다. Debian을 실행하려고 이전 버전 Android에 맞춰 만들어서 나오는 경고입니다.
2. Andflix를 열고 **Set up**을 누릅니다. Debian과 Chrome을 설치하므로 몇 분 걸립니다.

## 기능

- **FHD (1080p)**: 자동으로 설치되는 제3자 확장 [New Netflix 1080p](https://chromewebstore.google.com/detail/new-netflix-1080p/mdlbikciddolbenfkgggdegphnhmnfcg)로 영상을 FHD로 재생합니다. 따라서 언제든지 막힐 수 있습니다.
- **광고 차단**: 함께 설치되는 제가 만든 확장 [NFAB](https://github.com/hybrid-k/NFAB)가 광고를 없앱니다.
- **배속 버튼 부활**: 광고형 요금제의 웹에서는 숨겨지는 넷플릭스 배속 버튼을 되살립니다.
- **루트 불필요**: 메뉴는 웹뷰로 띄우고, 영상은 proot에서 CPU로 재생합니다. 느린 기기에서는 끊길 수 있습니다.
- **바로 다시 열림**: 나가거나 밀어서 닫으면 잠깐 멈출 뿐입니다. 30분이 지나면 꺼집니다.

FHD, 광고 차단, 배속 버튼은 상단 <img src=".github/settings.svg" width="18" align="top" alt="설정">으로 여는 설정에서 켜고 끌 수 있습니다.

## 라이선스

Andflix 코드는 [MIT](LICENSE) 라이선스입니다. APK에는 아래 프로그램이 함께 들어 있습니다.

| 이름 | 버전 | 라이선스 |
|---|---|---|
| [Termux:X11](https://github.com/termux/termux-x11/tree/9c566abe760ef2843403c058f538e3d5ac0a67b8) | 1.03.01 | GPL-3.0 |
| [PRoot](https://github.com/termux/proot/tree/v5.1.107.105) | 5.1.107.105 | GPL-2.0-or-later |
| [talloc](https://www.samba.org/ftp/talloc/talloc-2.6.0.tar.gz) | 2.6.0 | LGPL-3.0-or-later |
| [libandroid-shmem](https://github.com/termux/libandroid-shmem/tree/v0.7) | 0.7 | BSD-3-Clause |
| [XZ for Java](https://github.com/tukaani-project/xz-java/tree/v1.10) | 1.10 | 0BSD |
