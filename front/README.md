# React + Vite

This template provides a minimal setup to get React working in Vite with HMR and some Oxlint rules.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Oxc](https://oxc.rs)
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/)

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the Oxlint configuration

If you are developing a production application, we recommend using TypeScript with type-aware lint rules enabled. Check out the [TS template](https://github.com/vitejs/vite/tree/main/packages/create-vite/template-react-ts) for information on how to integrate TypeScript and Oxlint's TypeScript related rules in your project.

## 회원 인증 로컬 실행

1. 로컬 SMTP 서버를 시작합니다. 기본 주소는 `localhost:1025`입니다.
2. `back`에서 `.\gradlew.bat bootRun --args="--spring.profiles.active=auth-local"`을 실행합니다.
3. `front`에서 `npm ci`, `npm run dev`를 실행한 뒤 `http://localhost:5173/signup`에서 가입합니다.
4. 받은 편지함의 인증 링크를 가입에 사용한 브라우저에서 열고 이메일 인증을 완료합니다.

회원 데이터는 `back/build/auth-demo-db`의 로컬 H2 DB에 저장됩니다. SMTP 서버 변경 시
`MAIL_HOST`, `MAIL_PORT`, `MAIL_AUTH`, `MAIL_TLS`, `MAIL_USERNAME`, `MAIL_PASSWORD`,
`MAIL_FROM` 환경변수를 설정합니다. 프론트 주소가 바뀌면 `VERIFY_URL`에 이메일 인증 화면 주소를 지정합니다.
백엔드의 단독 데모 화면을 사용할 때는 `VERIFY_URL=http://127.0.0.1:8080/auth-test.html`로 설정하고
같은 주소에서 가입합니다.
