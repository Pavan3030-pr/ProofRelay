import {useState} from 'react';
import {ApiError,request,type Session} from './api';

export function AccountSettings({user}:{user:Session}){
 const [saving,setSaving]=useState(false),[error,setError]=useState(''),[expired,setExpired]=useState(false),[uncertain,setUncertain]=useState(false);
 return <section className="directory-content account-content">
  <p className="breadcrumb">Workspace / Account</p>
  <h1>Account security</h1>{user.passwordChangeRequired?<div className="recovery-required" role="status"><strong>Change your temporary password</strong><p>Your administrator recovered your account. Choose a private password before accessing the workspace.</p></div>:<p>Manage the password for your ProofRelay account.</p>}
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
   <h2>Change password</h2><p>Use a unique password. Changing it signs you out on every device when those sessions next make a request.</p>
   <label>Current password<input name="current" type="password" autoComplete="current-password" maxLength={72} required disabled={saving||expired||uncertain}/></label>
   <label>New password<input name="next" type="password" autoComplete="new-password" minLength={12} maxLength={72} required disabled={saving||expired||uncertain}/></label>
   <p className="muted">At least 12 characters, up to 72 UTF-8 bytes.</p>
   <label>Confirm new password<input name="confirm" type="password" autoComplete="new-password" minLength={12} maxLength={72} required disabled={saving||expired||uncertain}/></label>
   {error&&<p role="alert">{error} {expired||uncertain?<a href="/login">Sign in again</a>:null}</p>}
   <button className="primary" disabled={saving||expired||uncertain}>{saving?'Updating password…':'Change password'}</button>
  </form><p className="muted">If you cannot access your account, contact your organization administrator.</p>
 </section>
}
