import {
  defineConfig,
  loadEnv
} from 'vite'
import vue from '@vitejs/plugin-vue'
import {
  fileURLToPath,
  URL
} from 'node:url'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import {
  ElementPlusResolver
} from 'unplugin-vue-components/resolvers'
import process from 'node:process'
import Icons from 'unplugin-icons/vite'
import IconsResolver from 'unplugin-icons/resolver'
import { codeInspectorPlugin } from 'code-inspector-plugin';
export default defineConfig(({
  mode
}) => {
  const env = loadEnv(mode, process.cwd())

  return {
    plugins: [
      vue(),
      // 仅开发环境启用：点击页面元素跳转 VS Code
      mode === 'development' && codeInspectorPlugin({
        bundler: 'vite',
        editor: 'code',
        showSwitch: true,

      }),
      AutoImport({
        imports: ['vue', 'vue-router', 'pinia'],
        resolvers: [ElementPlusResolver(), IconsResolver({
          prefix: 'Icon', // 图标组件自动导入的前缀，可自定义
        }), ],

      }),
      Components({
        resolvers: [ElementPlusResolver(),
          IconsResolver({
            enabledCollections: ['ep'], // 允许自动导入 Element Plus 的图标集
          }),
        ],

      }),
      Icons({
        autoInstall: true, // 自动安装图标集
      }),
    ],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    // css: {
    //   preprocessorOptions: {
    //     scss: {
    //       // 全局注入变量文件，页面里不用再 import
    //       additionalData: '@use "@/styles/variable.scss" as *;',
    //     },
    //   },
    // },
    server: {
      host: '0.0.0.0', // 允许局域网/穿透工具访问
      allowedHosts: true, // 允许所有外部域名访问（Vite 3+ 需要，否则会报 403）
      port: 5174,
      strictPort: true,
      proxy: {
        '/admin': {
          target: env.VITE_APP_BASE_URL,
          changeOrigin: true,
        },
      },
    },
  }
})
