import {useEffect,useState} from 'react';
import {ApiError,request,type Member,type Session} from './api';

export function MemberRecovery({member,organization,user,onClose,onSaved}:{member:Member;organization:string;user:Session;onClose:()=>void;onSaved:()=>void}){
 const [temporary,setTemporary]=useState(''),[show,setShow]=useState(false),[saving,setSaving]=useState(false),[error,setError]=useState(''),[uncertain,setUncertain]=useState(false),[success,setSuccess]=useState(false),[copyMessage,setCopyMessage]=useState('');
 const generate=()=>{
  const bytes=new Uint8Array(20);crypto.getRandomValues(bytes);
  // 160 random bits, encoded as printable ASCII for safe password entry.
  setTemporary(Array.from(bytes,b=>b.toString(16).padStart(2,'0')).join(''));setShow(true);
 };
 return <dialog className="recovery-dialog" ref={node=>{if(node&&!node.open)node.showModal()}} onCancel={e=>{e.preventDefault();if(!saving){if(success)onSaved();else onClose()}}} aria-labelledby="recover-title">
  <h2 id="recover-title">Recover member access</h2>
  {success?<><p role="status">Member recovery recorded. The temporary password expires in 24 hours and must be changed before workspace access.</p><label>Temporary password<input readOnly type="text" value={temporary}/></label><div className="recovery-actions"><button onClick={async()=>{try{await navigator.clipboard.writeText(temporary);setCopyMessage('Copied. Share it privately.')}catch{setCopyMessage('Copy the password manually.')}}}>Copy password</button><button className="primary" onClick={onSaved}>Done</button></div><p role="status">{copyMessage}</p><p className="muted">This password is visible only in this dialog. It cannot be retrieved after closing.</p></>:<><p>Reset the sign-in password for <strong>{member.email}</strong>. Their existing sessions will be revoked. They must change the temporary password before viewing any organization data.</p>
  <form onSubmit={async e=>{
   e.preventDefault();if(saving||uncertain)return;
   const form=e.currentTarget,data=new FormData(form),current=String(data.get('admin-password'));
   if(temporary.length<16||new TextEncoder().encode(temporary).length>72){setError('Use a temporary password of at least 16 characters and at most 72 UTF-8 bytes.');return;}
   setSaving(true);setError('');
   try{await request<void>('/api/organizations/'+encodeURIComponent(organization)+'/members/'+encodeURIComponent(member.accountId)+'/password-reset',{method:'POST',headers:{'Content-Type':'application/json',[user.csrfHeader]:user.csrfToken},body:JSON.stringify({currentPassword:current,temporaryPassword:temporary})});form.reset();setSuccess(true);}
   catch(e){setError(e instanceof Error?e.message:'Unable to recover member access.');if(e instanceof ApiError&&(e.status===0||e.status===401))setUncertain(true);}
   finally{setSaving(false)}
  }}>
   <label>Your current password<input name="admin-password" type="password" autoComplete="current-password" required maxLength={72} disabled={saving||uncertain}/></label>
   <label>Temporary password<input type={show?'text':'password'} value={temporary} onChange={e=>setTemporary(e.target.value)} autoComplete="new-password" minLength={16} maxLength={72} required disabled={saving||uncertain}/></label>
   <div className="recovery-actions"><button type="button" onClick={generate} disabled={saving||uncertain}>Generate password</button><button type="button" onClick={()=>setShow(v=>!v)} disabled={saving}>{show?'Hide password':'Show password'}</button></div>
   <p className="muted">The temporary password expires in 24 hours. Share it privately with the member; the application never sends or stores it in readable form.</p>
   {error&&<p role="alert">{error}{uncertain?' Close the dialog and review recovery history before attempting another reset.':''}</p>}
   <div className="dialog-actions"><button type="button" disabled={saving} onClick={onClose}>Cancel</button><button className="primary" disabled={saving||uncertain}>{saving?'Recovering…':'Confirm password reset'}</button></div>
  </form></>}
 </dialog>
}

type Recovery={actor:string;member:string;createdAt:string};
export function RecoveryHistory({organization,version}:{organization:string;version:number}){
 const [rows,setRows]=useState<Recovery[]>([]),[loading,setLoading]=useState(true),[error,setError]=useState(''),[retry,setRetry]=useState(0);
 useEffect(()=>{
  const controller=new AbortController();setLoading(true);setError('');
  request<Recovery[]>('/api/organizations/'+encodeURIComponent(organization)+'/recovery-history',{signal:controller.signal}).then(r=>{if(!controller.signal.aborted)setRows(r)}).catch(e=>{if(!controller.signal.aborted)setError(e instanceof Error?e.message:'History unavailable.')}).finally(()=>{if(!controller.signal.aborted)setLoading(false)});
  return()=>controller.abort();
 },[organization,version,retry]);
 return <section className="recovery-history" aria-labelledby="recovery-history-title"><h2 id="recovery-history-title">Account recovery history</h2><p>Most recent administrator-initiated recoveries. Passwords are never included.</p>
 {loading?<p role="status">Loading recovery history…</p>:error?<p role="alert">{error} <button onClick={()=>setRetry(v=>v+1)}>Retry history</button></p>:rows.length===0?<p className="muted">No member password recoveries recorded.</p>:<ul>{rows.map((r,i)=><li key={r.createdAt+r.member+i}><strong>{r.member}</strong><span>Recovered by {r.actor}</span><time dateTime={r.createdAt}>{new Date(r.createdAt).toLocaleString(undefined,{dateStyle:'medium',timeStyle:'short'})}</time></li>)}</ul>}
 </section>
}
