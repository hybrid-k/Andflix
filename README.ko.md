# Andflix

[English](README.md) | 한국어

L1이 아닌 안드로이드 기기에서 하나의 앱만으로 넷플릭스를 FHD로 즐길 수 있습니다.

## 설치

ARM64, 안드로이드 8 이상, 빈 공간 2.5GB가 필요합니다. 설치한 뒤에는 약 1.5GB를 씁니다.

1. [릴리스 페이지](https://github.com/hybrid-k/Andflix/releases)에서 APK를 받아 설치합니다.
2. 루팅한 기기라면 루팅 프로그램에서 Andflix를 먼저 허용합니다. (선택적)
3. Andflix를 열고 **Set up**을 누릅니다. Debian과 Chrome을 설치하므로 몇 분 걸립니다.

루트 권한은 언제든 켜고 꺼도 됩니다. Debian, Chrome, 로그인은 그대로입니다.
루트 권한이 설정되어 있다면 chroot에서 실행하므로 proot로 실행하는 비루팅 기기보다 조금 더 빠르게 동작합니다.

## 알아둘 점

- 나가거나 밀어서 닫으면 잠깐 멈출 뿐이라 바로 다시 열립니다. 30분이 지나면 꺼지고, 바로 끄려면 아이콘을 길게 눌러 **Turn off**를 누릅니다.
- FHD는 자동으로 설치되는 제3자 확장 [New Netflix 1080p](https://chromewebstore.google.com/detail/new-netflix-1080p/mdlbikciddolbenfkgggdegphnhmnfcg)와 함께 동작합니다. 따라서 언제든지 막힐 수 있습니다.
- 영상은 CPU로 재생합니다. 느린 기기에서는 끊길 수 있습니다.