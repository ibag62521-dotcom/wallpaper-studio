# APK 배포 및 업데이트

자동 빌드는 비활성화되어 있습니다. 사용자 승인 이후 Actions에서 Android APK 워크플로를 직접 실행해야 테스트용 debug APK를 빌드합니다. debug APK는 com.wallpaperstudio.debug로 정식 앱과 분리되며, 러너의 임시 서명을 사용하므로 버전 간 덮어쓰기를 보장하지 않습니다.

정식 앱은 com.wallpaperstudio를 유지하고 동일한 개인 서명 키를 사용합니다. 최초 배포 전 개발자 PC에서 JDK keytool로 개인 키를 생성하고 안전하게 백업하세요.

```sh
keytool -genkeypair -v -keystore wallpaper.jks -storetype PKCS12 -alias wallpaper -keyalg RSA -keysize 2048 -validity 10000
```

GitHub CLI로 로그인한 상태에서 아래 명령을 로컬에서 실행하거나 저장소 Settings > Secrets and variables > Actions에서 등록합니다. 비밀번호는 프롬프트에서 입력하세요. 키 파일과 비밀번호를 저장소나 채팅에 올리지 마세요.

```sh
base64 -w0 wallpaper.jks | gh secret set WS_KEYSTORE_BASE64 -R ibag62521-dotcom/wallpaper-studio
gh secret set WS_STORE_PASSWORD -R ibag62521-dotcom/wallpaper-studio
gh secret set WS_KEY_ALIAS -R ibag62521-dotcom/wallpaper-studio
gh secret set WS_KEY_PASSWORD -R ibag62521-dotcom/wallpaper-studio
```

위 base64 명령은 GNU Linux 기준입니다. 키 별칭은 wallpaper이며 PKCS12의 키 비밀번호는 저장소 비밀번호와 동일하게 설정하세요. 키를 분실하거나 새 키로 교체하면 기존 정식 앱을 업데이트할 수 없을 수 있습니다.

Actions > Android APK > Run workflow에서 main을 선택하고 publish를 체크하면 debug 빌드 성공 후 정식 서명 APK를 검증하고 Releases에 v<run_number> 태그로 게시합니다. 새 배포는 재실행 대신 새 워크플로 실행으로 버전 코드를 증가시킵니다. 기존 최신 릴리스보다 낮은 번호를 게시하지 마세요.

정식 앱의 업데이트 확인 버튼은 공개 GitHub Releases API에서 최신 태그와 설치된 버전 코드를 비교합니다. 새 버전이 있으면 공식 GitHub 릴리스 페이지를 열며, 사용자가 APK를 내려받고 Android 설치 화면에서 승인합니다. 사진은 전송되지 않습니다. 앱 데이터는 동일 서명과 패키지명의 정상적인 덮어쓰기 설치 시 유지되지만, 편집 작업 저장 기능은 별도 구현이 필요합니다.

현재 빌드 및 업데이트 설치 검증은 완료되지 않았습니다.
