import AxeBuilder from '@axe-core/playwright';
import {test,expect} from '@playwright/test';
test('administrator workspace lifecycle',async({page},info)=>{
 await page.goto('http://localhost:5173');
 await page.getByRole('link',{name:'Sign in to workspace'}).click();
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 await expect(page).toHaveURL('http://localhost:5173/');
 await expect(page.getByRole('heading',{name:'Browser test organization'})).toBeVisible();
 await page.screenshot({path:info.outputPath('workspace.png'),fullPage:true});
 expect((await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
 const email='member-'+Date.now()+'@example.test';
 await page.getByLabel('Email',{exact:true}).fill(email);
 await page.getByLabel('Initial password').fill('ci-member-password-123');
 await page.getByRole('button',{name:'Add member'}).click();
 const row=page.getByRole('row').filter({hasText:email});
 await expect(row).toBeVisible();
 await row.getByRole('button',{name:'Remove'}).click();
 await page.getByRole('button',{name:'Confirm removal'}).click();
 await expect(row).toHaveCount(0);
 await page.getByRole('button',{name:'Sign out'}).click();
 await expect(page.getByRole('link',{name:'Sign in to workspace'})).toBeVisible();
});
test('mobile landing has no horizontal overflow',async({page})=>{
 await page.setViewportSize({width:390,height:844});
 await page.goto('http://localhost:5173');
 await expect(page.getByRole('link',{name:'Sign in to workspace'})).toBeVisible();
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth)).toBe(true);
});

for(const width of [390,768,1440])test('landing accessibility and layout '+width,async({page},info)=>{
 await page.setViewportSize({width,height:900});
 await page.goto('http://localhost:5173');
 await expect(page.getByRole('link',{name:'Sign in to workspace'})).toBeVisible();
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
 await page.screenshot({path:info.outputPath('landing-'+width+'.png'),fullPage:true});
 const result=await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze();
 expect(result.violations).toEqual([]);
});
