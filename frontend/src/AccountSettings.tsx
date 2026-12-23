import {useEffect,useState} from 'react';
import {ApiError,request,type Session} from './api';

export function AccountSettings({user}:{user:Session}){
 const [saving,setSaving]=useState(false),[error,setError]=useState(''),[expired,setExpired]=useState(false),[uncertain,setUncertain]=useState(false);
 return <section className="directory-content account-content">
  <p className="breadcrumb">Workspace / Account</p>
  <h1>Account security</h1>{user.passwordChangeRequired?<div className="recovery-required" role="status"><strong>Change your temporary password</strong><p>Your administrator recovered your account. Choose a private password before accessing the workspace.</p></div>:<p>Manage your password and protect access to your ProofRelay account.</p>}
  <div className="account-identity"><span className="eyebrow">Signed-in account</span><strong>{user.email}</strong></div>
  <form className="member-form account-form" onSubmit={async e=>{
   e.preventDefault();if(saving||uncertain||expired)return;
   const form=e.currentTarget,data=new FormData(form);
   const current=String(data.get('current')),next=String(data.get('next')),confirm=String(data.get('confirm'));
   setError('');
   if(next!==confirm){setError('The new passwords do not match.');return;}
   if(next.length<12||new TextEncoder().encode(next).length>72){setError('Use at least 12 characters and at most 72 UTF-8 bytes.');return;}
   if(next===current){setError('Choose a password different from your current password.');return;}
   setSaving(true);
   try{await request<void>('/api/account/password',{method:'POST',headers:{'Content-Type':'application/json',[user.csrfHeader]:user.csrfToken},body:JSON.stringify({currentPassword:current,newPassword:next})});form.reset();window.location.assign('/login?passwordChanged=1');}
   catch(e){setError(e instanceof Error?e.message:'Unable to change your password.');setExpired(e instanceof ApiError&&e.status===401);setUncertain(e instanceof ApiError&&e.status===0);}
   finally{setSaving(false);}
  }}>
   <h2>Change password</h2><p>Use a unique password. Changing it signs you out on every device and invalidates your current recovery code.</p>
   <label>Current password<input name="current" type="password" autoComplete="current-password" maxLength={72} required disabled={saving||expired||uncertain}/></label>
   <label>New password<input name="next" type="password" autoComplete="new-password" minLength={12} maxLength={72} required disabled={saving||expired||uncertain}/></label>
   <p className="muted">At least 12 characters, up to 72 UTF-8 bytes.</p>
   <label>Confirm new password<input name="confirm" type="password" autoComplete="new-password" minLength={12} maxLength={72} required disabled={saving||expired||uncertain}/></label>
   {error&&<p role="alert">{error} {expired||uncertain?<a href="/login">Sign in again</a>:null}</p>}
   <button className="primary" disabled={saving||expired||uncertain}>{saving?'Updating password…':'Change password'}</button>
  </form>{!user.passwordChangeRequired&&<RecoveryCode user={user}/>}<p className="muted">If you cannot access your account, use your saved recovery code or contact your organization administrator.</p>
 </section>
}

type RecoveryStatus={configured:boolean;createdAt:string|null};
function RecoveryCode({user}:{user:Session}){
 const [status,setStatus]=useState<RecoveryStatus|null>(null),[loading,setLoading]=useState(true),[error,setError]=useState('');
 const [saving,setSaving]=useState(false),[code,setCode]=useState(''),[copied,setCopied]=useState(false),[uncertain,setUncertain]=useState(false);
 async function refresh(signal?:AbortSignal){
  setLoading(true);setError('');
  try{setStatus(await request<RecoveryStatus>('/api/account/recovery-code',{signal}));setUncertain(false);}
  catch(e){if(!signal?.aborted)setError(e instanceof Error?e.message:'Unable to check recovery setup.');}
  finally{if(!signal?.aborted)setLoading(false);}
 }
 useEffect(()=>{const controller=new AbortController();void refresh(controller.signal);return()=>controller.abort();},[user.email]);
 return <section aria-labelledby="recovery-code-title" className="member-form account-form recovery-code-panel">
  <div><h2 id="recovery-code-title">Recovery code</h2><p>Restore access if you forget your password. Keep the one-time code somewhere private, such as a password manager. It is not sent by email.</p></div>
  {loading?<p role="status">Checking recovery setup…</p>:status?<div className="recovery-code-status"><strong>{status.configured?'Recovery code configured':'Recovery code not set up'}</strong><p>{status.configured?'Only the latest code works. It cannot be viewed again.':'Set up recovery now to avoid losing access to your workspace.'}</p></div>:null}
  {error&&<p role="alert">{error}</p>}
  {(uncertain||(!loading&&!status))&&<button type="button" onClick={()=>void refresh()} disabled={loading}>Check recovery status</button>}
  {code?<div className="recovery-secret" role="status">
   <h3>Save this recovery code now</h3>
   <p>It is displayed only once. Anyone with your email and code can reset your password. Generating a new code invalidates the previous one.</p>
   <label>One-time recovery code<input aria-label="One-time recovery code" type="text" value={code} readOnly autoComplete="off" spellCheck={false} onFocus={e=>e.currentTarget.select()}/></label>
   <div className="recovery-code-actions"><button type="button" onClick={async()=>{try{await navigator.clipboard.writeText(code);setCopied(true);}catch{setCopied(false);}}}>{copied?'Copied':'Copy code'}</button><button className="primary" type="button" onClick={()=>{setCode('');setCopied(false);}}>I saved my code</button></div>
  </div>:status&&!loading&&!uncertain?<form className="recovery-code-form" onSubmit={async e=>{
   e.preventDefault();if(saving)return;
   const form=e.currentTarget,password=String(new FormData(form).get('recovery-password'));
   setError('');setSaving(true);setCopied(false);
   try{const result=await request<{code:string;status:RecoveryStatus}>('/api/account/recovery-code',{method:'POST',headers:{'Content-Type':'application/json',[user.csrfHeader]:user.csrfToken},body:JSON.stringify({currentPassword:password})});form.reset();setStatus(result.status);setCode(result.code);}
   catch(e){setError(e instanceof Error?e.message:'Unable to generate a recovery code.');if(e instanceof ApiError&&e.status===0)setUncertain(true);}
   finally{setSaving(false);}
  }}>
   <label>Confirm current password for recovery<input name="recovery-password" type="password" autoComplete="current-password" required maxLength={72} disabled={saving}/></label>
   {status.configured&&<p className="muted">Replacing your code makes the previous code unusable.</p>}
   <button className="primary" disabled={saving}>{saving?'Generating…':status.configured?'Replace recovery code':'Generate recovery code'}</button>
  </form>:null}
 </section>
}
