import {defineConfig} from 'vite';
const backend='http://localhost:8080';
const authProxy={target:backend,autoRewrite:true};
export default defineConfig({server:{proxy:{'/api':backend,'/login':authProxy,'/logout':authProxy}}});
