import {defineConfig} from '@playwright/test';
export default defineConfig({
 testDir:'./e2e',
 timeout:45000,
 workers:1,
 reporter:[['list'],['html',{open:'never'}]],
 use:{launchOptions:process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE?{executablePath:process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE,args:process.env.PLAYWRIGHT_RESTRICTED_RUNTIME?['--no-zygote','--single-process','--disable-dev-shm-usage']:[]}:{},trace:'retain-on-failure'},
});
