import AxeBuilder from '@axe-core/playwright';
import {test,expect} from '@playwright/test';
import {readFile} from 'node:fs/promises';
test('administrator workspace lifecycle',async({page},info)=>{
 await page.goto('http://localhost:5173');
 await page.getByRole('link',{name:'Sign in to workspace'}).click();
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 await expect(page).toHaveURL('http://localhost:5173/');
 await expect(page.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
 await page.getByRole('button',{name:'Member directory'}).click();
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
 await page.getByRole('button',{name:'Member directory'}).click();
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
 await page.getByRole('button',{name:'+ Add requirement'}).click();
 await page.getByLabel('Requirement 2',{exact:true}).fill('inspection REPORT');
 await page.getByRole('button',{name:'Review draft'}).click();
 await expect(page.getByRole('alert')).toContainText('distinct description');
 await page.getByRole('button',{name:'Remove requirement 2'}).click();
 await page.getByRole('button',{name:'Review draft'}).click();
 await expect(page.getByRole('heading',{name:title})).toBeVisible();
 await page.screenshot({path:info.outputPath('draft-review.png'),fullPage:true});
 await page.getByRole('button',{name:'Save handover draft'}).click();
 await expect(page.getByRole('row').filter({hasText:title})).toBeVisible();
 await page.reload();
 await page.getByRole('button',{name:'Handovers',exact:true}).click();
 await page.getByRole('button',{name:/Needs your action/}).click();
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
 await page.getByRole('button',{name:'Member directory'}).click();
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
 await expect(page.getByText('Authorised teams create persistent handovers,',{exact:false})).toBeVisible();
 await page.locator('.precision-actions').getByRole('link',{name:'How it works'}).click();
 await expect(page).toHaveURL(/#handover-standard$/);
 await expect(page.getByRole('heading',{name:'One record. Three decisions.'})).toBeVisible();
 await page.locator('.public-navigation').getByRole('link',{name:'Sign in',exact:true}).click();
 await expect(page.getByLabel('Work email')).toBeVisible();
});

test('evidence correction and acceptance transfer real ownership',async({page,browser},info)=>{
 await page.goto('http://localhost:5173/login');
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 await page.getByRole('button',{name:'Member directory'}).click();
 const email='reviewer-'+Date.now()+'@example.test';
 await page.getByLabel('Email',{exact:true}).fill(email);
 await page.getByLabel('Initial password').fill('ci-member-password-123');
 await page.getByRole('button',{name:'Add member'}).click();
 await expect(page.getByRole('row').filter({hasText:email})).toBeVisible();
 await page.getByRole('button',{name:'Handovers',exact:true}).click();
 await page.getByRole('button',{name:'Prepare handover'}).click();
 const title='Water pump acceptance '+Date.now();
 await page.getByLabel('Handover title').fill(title);
 await page.getByLabel('Proposed receiver email').fill(email);
 await page.getByLabel('Requirement 1',{exact:true}).fill('Maintenance report');
 await page.getByRole('button',{name:'Review draft'}).click();
 await page.getByRole('button',{name:'Save handover draft'}).click();
 await page.getByRole('button',{name:title,exact:true}).click();
 await expect(page.getByRole('button',{name:'Offer for acceptance'})).toBeDisabled();
 const upload=async(content:string)=>{
   await page.getByLabel('File for requirement 1').setInputFiles({name:'report.txt',mimeType:'text/plain',buffer:Buffer.from(content)});
   await page.getByRole('button',{name:'Attach evidence',exact:true}).click();
   await expect(page.getByText('1 of 1 requirements attached')).toBeVisible();
 };
 const offer=async()=>{
   await page.getByRole('button',{name:'Offer for acceptance'}).click();
   await page.getByRole('button',{name:'Confirm offer'}).click();
   await expect(page.getByText('Awaiting acceptance',{exact:true})).toBeVisible();
 };
 await upload('First version');
 await offer();
 const reviewerContext=await browser.newContext();
 const reviewer=await reviewerContext.newPage();
 try{
   await reviewer.goto('http://localhost:5173/login');
   await reviewer.getByLabel('Work email').fill(email);
   await reviewer.getByLabel('Password',{exact:true}).fill('ci-member-password-123');
   await reviewer.getByRole('button',{name:'Sign in',exact:true}).click();
   await reviewer.getByRole('button',{name:'Handovers',exact:true}).click();
   await reviewer.getByRole('button',{name:/Needs your action/}).click();
   await expect(reviewer.getByRole('button',{name:title,exact:true})).toBeVisible();
   await reviewer.getByRole('button',{name:title,exact:true}).click();
   await expect(reviewer.getByRole('button',{name:'Accept responsibility'})).toBeVisible();
   const download=reviewer.waitForEvent('download');
   await reviewer.getByRole('link',{name:'report.txt ↓'}).click();
   expect((await download).suggestedFilename()).toBe('report.txt');
   await reviewer.getByLabel('Correction reason').fill('Add meter reading');
   await reviewer.getByRole('button',{name:'Return for correction'}).click();
   await expect(reviewer.getByText('Returned for correction',{exact:true}).first()).toBeVisible();
   await page.getByRole('button',{name:'Refresh record'}).click();
   await expect(page.getByText('0 of 1 requirements attached')).toBeVisible();
   await expect(page.getByText('Add meter reading',{exact:true})).toBeVisible();
   await upload('Corrected version with meter reading');
   await offer();
   await reviewer.getByRole('button',{name:'Refresh record'}).click();
   await reviewer.getByRole('button',{name:'Accept responsibility'}).click();
   await reviewer.getByRole('button',{name:'Confirm accept'}).click();
   await expect(reviewer.getByText('Accepted',{exact:true})).toBeVisible();
   await expect(reviewer.locator('.ownership-strip').getByText(email,{exact:true})).toBeVisible();
   await expect(reviewer.getByRole('button',{name:'Attach evidence',exact:true})).toHaveCount(0);
   await expect(reviewer.locator('.ownership-strip .accepted-owner')).toContainText(email);
   const receiptDownload=reviewer.waitForEvent('download');
   await reviewer.getByRole('link',{name:'Download acceptance receipt'}).click();
   const receipt=await receiptDownload;
   expect(receipt.suggestedFilename()).toMatch(/^proofrelay-acceptance-.*\.txt$/);
   const receiptFile=await receipt.path();
   expect(receiptFile).toBeTruthy();
   const result=await readFile(receiptFile!,'utf8');
   expect(result).toContain('Status: ACCEPTED');
   expect(result).toContain('Current owner: '+email);
   expect(result).toContain('Add meter reading');
   expect(result).toContain('SHA-256:');
   await reviewer.screenshot({path:info.outputPath('receipt-ready.png'),fullPage:true});
   await reviewer.screenshot({path:info.outputPath('accepted-transfer.png'),fullPage:true});
   for(const width of [390,768,1440]){
     await reviewer.setViewportSize({width,height:900});
     expect(await reviewer.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
     await reviewer.screenshot({path:info.outputPath('accepted-'+width+'.png'),fullPage:true});
     expect((await new AxeBuilder({page:reviewer}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
   }
   await page.getByRole('button',{name:'Refresh record'}).click();
   await expect(page.locator('.ownership-strip').getByText(email,{exact:true})).toBeVisible();
 }finally{await reviewerContext.close()}
});


test('public preview exercises correction and acceptance without server writes',async({page},info)=>{
 await page.setViewportSize({width:390,height:844});
 const writes:string[]=[];
 page.on('request',req=>{if(['POST','PUT','DELETE','PATCH'].includes(req.method()))writes.push(req.url())});
 await page.goto('http://localhost:5173');
 await page.getByRole('link',{name:'Try interactive preview'}).click();
 await expect(page).toHaveURL(/#product-preview$/);
 const preview=page.getByRole('region',{name:'Try a maintenance handover.'});
 await expect(preview.getByText('Synthetic data only.',{exact:false})).toBeVisible();
 await expect(preview.getByRole('button',{name:'Offer sample for acceptance'})).toBeDisabled();
 const attach=async()=>{
  await preview.getByRole('button',{name:'Attach sample report'}).click();
  await preview.getByRole('button',{name:'Attach sample checklist'}).click();
  await preview.getByRole('button',{name:'Offer sample for acceptance'}).click();
 };
 await attach();
 await expect(preview.getByText('Awaiting acceptance',{exact:true})).toBeVisible();
 await preview.getByRole('button',{name:'Request correction'}).click();
 await expect(preview.getByText('Returned for correction',{exact:true}).first()).toBeVisible();
 await expect(preview.getByText('0 of 2 attached')).toBeVisible();
 await attach();
 await preview.getByRole('button',{name:'Accept sample responsibility'}).click();
 await expect(preview.getByText('Accepted',{exact:true})).toBeVisible();
 await expect(preview.locator('.preview-owner-note')).toContainText('Site operations');
 const pending=page.waitForEvent('download');
 await preview.getByRole('button',{name:'Download sample receipt'}).click();
 const receipt=await pending;
 expect(receipt.suggestedFilename()).toBe('proofrelay-sample-acceptance-receipt.txt');
 const contents=await readFile((await receipt.path())!,'utf8');
 expect(contents).toContain('SYNTHETIC PUBLIC PREVIEW');
 expect(contents).toContain('Returned for correction');
 expect(contents).toContain('Current owner: Site operations');
 expect(writes).toEqual([]);
 for(const width of [390,768,1440]){
  await page.setViewportSize({width,height:900});
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
  await preview.screenshot({path:info.outputPath('public-preview-'+width+'.png')});
  expect((await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
 }
 await preview.getByRole('button',{name:'Reset preview'}).click();
 await expect(preview.getByRole('button',{name:'Offer sample for acceptance'})).toBeDisabled();
 await expect(preview.getByText('Draft',{exact:true})).toBeVisible();
});

test('real register searches all pages and maintains queue counts',async({page},info)=>{
 await page.goto('http://localhost:5173/login');
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
 const session=await (await page.request.get('http://localhost:5173/api/session')).json();
 const org=(await (await page.request.get('http://localhost:5173/api/organizations')).json())[0].organizationId;
 const base='http://localhost:5173/api/organizations/'+org;
 const email='paging-'+Date.now()+'@example.test';
 const headers={[session.csrfHeader]:session.csrfToken};
 const member=await page.request.post(base+'/members',{headers,data:{email,password:'ci-paging-password-123',role:'TECHNICIAN'}});
 expect(member.status()).toBe(201);
 const prefix='Paging scenario '+Date.now();
 for(let i=0;i<27;i++){
  const response=await page.request.post(base+'/handovers',{headers,data:{title:prefix+' / '+i,receiver:email,requirements:['Inspection report']}});
  expect(response.status()).toBe(201);
 }
 await page.getByRole('button',{name:/Needs your action/}).click();
 await page.getByLabel('Search handovers').fill(prefix);
 await expect(page.getByText('Showing 1–25 of 27 matching records',{exact:false})).toBeVisible();
 await expect(page.getByRole('row').filter({hasText:prefix})).toHaveCount(25);
 await page.getByRole('button',{name:'Next',exact:true}).click();
 await expect(page.getByText('Showing 26–27 of 27 matching records',{exact:false})).toBeVisible();
 await expect(page.getByRole('row').filter({hasText:prefix})).toHaveCount(2);
 const download=page.waitForEvent('download');
 await page.getByRole('button',{name:'Export matching CSV'}).click();
 const csv=await download;
 expect(csv.suggestedFilename()).toBe('proofrelay-handover-register.csv');
 const csvContent=await readFile((await csv.path())!,'utf8');
 expect(csvContent.trim().split('\r\n')).toHaveLength(28);
 expect(csvContent).toContain(prefix+' / 0');expect(csvContent).toContain(prefix+' / 26');
 expect(csvContent).not.toContain('Water pump acceptance');
 await page.screenshot({path:info.outputPath('register-page-2.png'),fullPage:true});
 await page.getByLabel('Search handovers').fill(prefix+' / 0');
 await expect(page.getByText('Showing 1–1 of 1 matching records',{exact:false})).toBeVisible();
 await expect(page.getByRole('button',{name:prefix+' / 0',exact:true})).toBeVisible();
});

test('account security changes password and revokes another browser session',async({page,browser},info)=>{
 await page.goto('http://localhost:5173/login');
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
 const session=await (await page.request.get('http://localhost:5173/api/session')).json();
 const org=(await (await page.request.get('http://localhost:5173/api/organizations')).json())[0].organizationId;
 const email='credentials-'+Date.now()+'@example.test',old='ci-member-initial-password-123',replacement='ci-member-replacement-456';
 expect((await page.request.post('http://localhost:5173/api/organizations/'+org+'/members',{headers:{[session.csrfHeader]:session.csrfToken},data:{email,password:old,role:'TECHNICIAN'}})).status()).toBe(201);
 const first=await browser.newContext(),second=await browser.newContext();
 try{
  const a=await first.newPage(),b=await second.newPage();
  const signin=async(p:typeof a,password:string)=>{
   await p.goto('http://localhost:5173/login');await p.getByLabel('Work email').fill(email);await p.getByLabel('Password',{exact:true}).fill(password);await p.getByRole('button',{name:'Sign in',exact:true}).click();await expect(p.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
  };
  await signin(a,old);await signin(b,old);
  await a.getByRole('button',{name:'Account security'}).click();
  await expect(a.getByRole('heading',{name:'Account security'})).toBeVisible();
  await a.setViewportSize({width:390,height:900});
  expect(await a.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
  expect((await new AxeBuilder({page:a}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
  await a.screenshot({path:info.outputPath('account-security-mobile.png'),fullPage:true});
  await a.setViewportSize({width:1440,height:900});
  await a.screenshot({path:info.outputPath('account-security.png'),fullPage:true});
  await a.getByLabel('Current password',{exact:true}).fill(old);
  await a.getByLabel('New password',{exact:true}).fill(replacement);
  await a.getByLabel('Confirm new password',{exact:true}).fill('ci-nonmatching-password');
  await a.getByRole('button',{name:'Change password',exact:true}).click();
  await expect(a.getByRole('alert')).toContainText('do not match');
  await a.getByLabel('Confirm new password',{exact:true}).fill(replacement);
  await a.getByRole('button',{name:'Change password',exact:true}).click();
  await expect(a.getByText('Password changed. Sign in using your new password.')).toBeVisible();
  expect((await b.request.get('http://localhost:5173/api/session')).status()).toBe(401);
  await signin(a,replacement);
 }finally{await first.close();await second.close()}
});

test('acceptance target persists and supports deadline filtering',async({page},info)=>{
 await page.goto('http://localhost:5173/login');
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
 const session=await (await page.request.get('http://localhost:5173/api/session')).json();
 const org=(await (await page.request.get('http://localhost:5173/api/organizations')).json())[0].organizationId;
 const email='target-'+Date.now()+'@example.test';
 expect((await page.request.post('http://localhost:5173/api/organizations/'+org+'/members',{headers:{[session.csrfHeader]:session.csrfToken},data:{email,password:'ci-target-member-password',role:'TECHNICIAN'}})).status()).toBe(201);
 const title='Scheduled maintenance '+Date.now();
 await page.getByRole('button',{name:'Prepare handover'}).click();
 await page.getByLabel('Handover title').fill(title);
 await page.getByLabel('Proposed receiver email').fill(email);
 // The runner uses UTC; enter a local date 2 hours in the future.
 const target=new Date(Date.now()+2*60*60*1000); const local=new Date(target.getTime()-target.getTimezoneOffset()*60*1000).toISOString().slice(0,16);
 await page.getByLabel('Acceptance target (optional)').fill(local);
 await page.getByLabel('Requirement 1').fill('Maintenance inspection');
 await page.getByRole('button',{name:'Review draft'}).click();
 await expect(page.getByText('Acceptance target:',{exact:false})).toBeVisible();
 await page.getByRole('button',{name:'Save handover draft'}).click();
 await page.getByLabel('Search handovers').fill(title);
 await page.getByRole('combobox',{name:'Acceptance target',exact:true}).selectOption('DUE_SOON');
 await expect(page.getByRole('row').filter({hasText:title})).toContainText('Due within 24 hours');
 await page.screenshot({path:info.outputPath('scheduled-register.png'),fullPage:true});
 await page.getByRole('button',{name:title,exact:true}).click();
 await expect(page.locator('.detail-target')).toContainText('Due within 24 hours');
 await expect(page.locator('.ownership-strip')).toContainText('admin@example.test');
 expect((await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
});

test('administrator recovery revokes active sessions and forces restricted member password change',async({page,browser},info)=>{
 await page.goto('http://localhost:5173/login');
 await page.getByLabel('Work email').fill('admin@example.test');
 await page.getByLabel('Password',{exact:true}).fill('ci-browser-password-123');
 await page.getByRole('button',{name:'Sign in',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
 const session=await (await page.request.get('http://localhost:5173/api/session')).json();
 const org=(await (await page.request.get('http://localhost:5173/api/organizations')).json())[0].organizationId;
 const email='recover-'+Date.now()+'@example.test',old='ci-old-member-password-123',temporary='ci-recovery-temporary-password-456',replacement='ci-recovery-replacement-789';
 expect((await page.request.post('http://localhost:5173/api/organizations/'+org+'/members',{headers:{[session.csrfHeader]:session.csrfToken},data:{email,password:old,role:'TECHNICIAN'}})).status()).toBe(201);
 const context=await browser.newContext();
 try{
  const member=await context.newPage();
  const signIn=async(password:string)=>{
   await member.goto('http://localhost:5173/login');
   await member.getByLabel('Work email').fill(email);
   await member.getByLabel('Password',{exact:true}).fill(password);
   await member.getByRole('button',{name:'Sign in',exact:true}).click();
  };
  await signIn(old);await expect(member.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
  await page.getByRole('button',{name:'Member directory'}).click();
  await page.getByRole('row').filter({hasText:email}).getByRole('button',{name:'Recover access'}).click();
  const dialog=page.getByRole('dialog',{name:'Recover member access'});
  await expect(dialog).toBeVisible();
  await page.setViewportSize({width:390,height:900});
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
  expect((await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21a','wcag21aa']).analyze()).violations).toEqual([]);
  await page.screenshot({path:info.outputPath('recovery-dialog-mobile.png'),fullPage:true});
  await page.setViewportSize({width:1440,height:900});
  await dialog.getByLabel('Your current password').fill('ci-browser-password-123');
  await dialog.getByLabel('Temporary password',{exact:true}).fill(temporary);
  await dialog.getByRole('button',{name:'Confirm password reset'}).click();
  await expect(dialog.getByText('Member recovery recorded.',{exact:false})).toBeVisible();
  await dialog.getByRole('button',{name:'Done',exact:true}).click();
  await expect(page.getByRole('region',{name:'Account recovery history'}).getByText(email,{exact:true})).toBeVisible();
  await page.screenshot({path:info.outputPath('recovery-history.png'),fullPage:true});
  expect((await member.request.get('http://localhost:5173/api/session')).status()).toBe(401);
  await signIn(temporary);
  await expect(member.getByText('Change your temporary password',{exact:true})).toBeVisible();
  expect((await member.request.get('http://localhost:5173/api/organizations')).status()).toBe(403);
  await member.getByLabel('Current password',{exact:true}).fill(temporary);
  await member.getByLabel('New password',{exact:true}).fill(replacement);
  await member.getByLabel('Confirm new password',{exact:true}).fill(replacement);
  await member.getByRole('button',{name:'Change password',exact:true}).click();
  await expect(member.getByText('Password changed. Sign in using your new password.')).toBeVisible();
  await signIn(replacement);await expect(member.getByRole('heading',{name:'Handovers',exact:true})).toBeVisible();
 }finally{await context.close().catch(()=>{})}
});
