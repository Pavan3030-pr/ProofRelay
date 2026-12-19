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

test('handover preparation persists and is searchable',async({page},info)=>{
 await page.goto('http://localhost:5173');
 await page.getByRole('link',{name:'Sign in to workspace'}).click();
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 const email='receiver-'+Date.now()+'@example.test';
 await page.getByLabel('Email',{exact:true}).fill(email);
 await page.getByLabel('Initial password').fill('ci-member-password-123');
 await page.getByRole('button',{name:'Add member'}).click();
 await expect(page.getByRole('row').filter({hasText:email})).toBeVisible();
 await page.getByRole('button',{name:'Handovers',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
 await page.getByRole('button',{name:'Prepare handover'}).click();
 const title='Pump inspection '+Date.now();
 await page.getByLabel('Handover title').fill(title);
 await page.getByLabel('Proposed receiver email').fill(email);
 await page.getByLabel('Requirement 1',{exact:true}).fill('Inspection report');
 await page.getByRole('button',{name:'Review draft'}).click();
 await expect(page.getByRole('heading',{name:title})).toBeVisible();
 await page.screenshot({path:info.outputPath('draft-review.png'),fullPage:true});
 await page.getByRole('button',{name:'Save handover draft'}).click();
 await expect(page.getByRole('row').filter({hasText:title})).toBeVisible();
 await page.reload();
 await page.getByRole('button',{name:'Handovers',exact:true}).click();
 await page.getByLabel('Search handovers').fill(title);
 await expect(page.getByRole('row').filter({hasText:title})).toBeVisible();
 await page.screenshot({path:info.outputPath('handover-register.png'),fullPage:true});
 expect((await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
 for(const width of [390,768]){
  await page.setViewportSize({width,height:844});
  await expect(page.getByRole('row').filter({hasText:title})).toBeVisible();
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
  await page.screenshot({path:info.outputPath('populated-register-'+width+'.png'),fullPage:true});
  expect((await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
 }
});

for(const width of [390,768])test('authenticated workspace responsive '+width,async({page},info)=>{
 await page.setViewportSize({width,height:844});
 await page.goto('http://localhost:5173');
 await page.getByRole('link',{name:'Sign in to workspace'}).click();
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Browser test organization'})).toBeVisible();
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
 await page.screenshot({path:info.outputPath('directory-'+width+'.png'),fullPage:true});
 await page.getByRole('button',{name:'Handovers',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
 await page.getByRole('button',{name:'Prepare handover'}).click();
 await expect(page.getByRole('heading',{name:'Prepare a handover'})).toBeVisible();
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
 await page.screenshot({path:info.outputPath('prepare-'+width+'.png'),fullPage:true});
 expect((await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
});

for(const width of [390,768,1440])test('commercial landing navigation '+width,async({page})=>{
 await page.setViewportSize({width,height:900});
 await page.goto('http://localhost:5173');
 await expect(page.getByRole('heading',{name:/Responsibility,\s*accounted for/})).toBeVisible();
 await expect(page.getByText('Illustrative record / 024')).toBeVisible();
 await expect(page.getByText('Organization access and persistent handover drafts.',{exact:false})).toBeVisible();
 await page.locator('.precision-actions').getByRole('link',{name:'How it works'}).click();
 await expect(page).toHaveURL(/#handover-standard$/);
 await expect(page.getByRole('heading',{name:'One record. Three decisions.'})).toBeVisible();
 await page.locator('.public-navigation').getByRole('link',{name:'Sign in',exact:true}).click();
 await expect(page.getByLabel('Work email')).toBeVisible();
});
