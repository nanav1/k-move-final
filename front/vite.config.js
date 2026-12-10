import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig(({ mode }) => {

    const env = loadEnv(mode, process.cwd(), "");
    const apiTarget = env.SISA_IT || "http://localhost:8080";

    return {
        plugins: [react()],

        // 개발서버 설정
        server: {
            proxy: {
                "/api": {
                    target: apiTarget,
                    changeOrigin: true
                }
            }
        }
    };
});