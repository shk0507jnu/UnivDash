# UnivDash

Java Swing으로 구현한 대학생 과제·시험·프로젝트 일정 관리 프로그램입니다.

## 주요 기능

- 과목별 일정 등록·검색·분류
- 텍스트·LMS 달력 HTML에서 일정 후보 추출, 선택 저장 및 원문 링크 보존
- 마감일·중요도 정렬, 완료 상태와 달성률 관리
- 공유 코드로 일정 공유 및 진행 상태 새로고침

## 실행

Java 17 이상에서 `run.bat`을 실행하거나 아래 명령을 사용합니다.

```sh
java -jar dist/UnivDash.jar
```

공유 기능은 `server.bat`으로 서버를 먼저 실행합니다.

## 개발 도구 출처

코드 작성·수정·디버깅·테스트에 [OpenAI Codex](https://openai.com/codex/)를 활용했습니다.
