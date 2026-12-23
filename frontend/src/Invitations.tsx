import {useEffect,useState} from 'react';
import {request,ApiError,type Session} from './api';
type Invitation={id:string;email:string;role:'TECHNICIAN'|'SUPERVISOR';expiresAt:string};
type Issued={invitation:Invitation;code:string};

export function Invitations({organization,user}:{organization:string;user:Session}){
 const path='/api/organizations/'+encodeURIComponent(organization)+'/invitations';
 const [pending,setPending]=useState<Invitation[]>([]),[loading,setLoading]=useState(true),[busy,setBusy]=useState(false);
 const [error,setError]=useState(''),[notice,setNotice]=useState(''),[issued,setIssued]=useState<Issued|null>(null),[uncertain,setUncertain]=useState(false);
 async function refresh(signal?:AbortSignal){
  setLoading(true);
  try{setPending(await request<Invitation[]>(path,{signal}));setUncertain(false);}
  catch(e){if(!signal?.aborted)setError(e instanceof Error?e.message:'Unable to load invitations.');}
  finally{if(!signal?.aborted)setLoading(false);}
 }
 useEffect(()=>{const c=new AbortController();void refresh(c.signal);return()=>c.abort()},[path]);
 const headers={[user.csrfHeader]:user.csrfToken};
 return <section className="member-form invitation-panel" aria-labelledby="invite-heading">
  <div><h2 id="invite-heading">Invite teammates</h2><p>Invite a new teammate to choose their own password. Share their one-time code privately. It expires after 48 hours.</p></div>
  {error&&<p role="alert">{error}</p>}{notice&&<p role="status">{notice}</p>}
  {issued?<div className="recovery-secret">
   <h3>Invitation ready</h3><p>Send <strong>{issued.invitation.email}</strong> to <a href="/join" target="_blank" rel="noreferrer">the join page</a> and share this code privately. It cannot be viewed again.</p>
   <label>One-time invitation code<input type="text" autoComplete="off" spellCheck={false} readOnly value={issued.code} onFocus={e=>e.currentTarget.select()}/></label>
   <div className="recovery-code-actions"><button type="button" onClick={async()=>{try{await navigator.clipboard.writeText(location.origin+'/join\nInvited email: '+issued.invitation.email+'\nInvitation code: '+issued.code);setNotice('Invitation details copied. Share privately.');}catch{setNotice('Select the code and copy it manually.');}}}>Copy invitation details</button><button className="primary" type="button" onClick={()=>{setIssued(null);setNotice('')}}>Done</button></div>
  </div>:<form className="recovery-code-form" onSubmit={async e=>{
   e.preventDefault();if(busy||uncertain||loading)return;
   const form=e.currentTarget,values=new FormData(form);
   if(pending.some(i=>i.email===String(values.get('invited-email')).trim().toLowerCase())&&!window.confirm('Replace the existing invitation? Its previous code will stop working.'))return;
   setBusy(true);setError('');setNotice('');
   try{
    const result=await request<Issued>(path,{method:'POST',headers:{...headers,'Content-Type':'application/json'},body:JSON.stringify({email:String(values.get('invited-email')),role:String(values.get('invite-role'))})});
    form.reset();setIssued(result);await refresh();
   }catch(e){setError(e instanceof Error?e.message:'Unable to create invitation.');if(e instanceof ApiError&&e.status===0)setUncertain(true);}
   finally{setBusy(false);}
  }}>
   <label>Invited email<input name="invited-email" type="email" required maxLength={254} autoComplete="email" disabled={busy}/></label>
   <label>Invitation role<select aria-label="Invitation role" name="invite-role" disabled={busy}><option>TECHNICIAN</option><option>SUPERVISOR</option></select></label>
   <button className="primary" disabled={busy||loading||uncertain}>{busy?'Creating…':'Create invitation'}</button>
  </form>}
  <div className="invitation-list-heading"><h3>Pending invitations</h3><button type="button" disabled={loading||busy} onClick={()=>{setError('');void refresh()}}>Refresh invitations</button></div>
  {loading?<p role="status">Loading invitations…</p>:pending.length===0?<p className="muted">No pending invitations.</p>:<ul className="invitation-list">{pending.map(i=><li key={i.id}><div><strong>{i.email}</strong><p className="muted">{i.role} · Expires {new Date(i.expiresAt).toLocaleString()}</p></div><button type="button" disabled={busy||uncertain} aria-label={'Revoke invitation for '+i.email} onClick={async()=>{
   if(!window.confirm('Revoke this invitation? The previous code will no longer work.'))return;
   setBusy(true);setError('');setNotice('');
   try{await request<void>(path+'/'+i.id,{method:'DELETE',headers});if(issued?.invitation.id===i.id)setIssued(null);setNotice('Invitation revoked.');await refresh();}
   catch(e){setError(e instanceof Error?e.message:'Unable to revoke invitation.');if(e instanceof ApiError&&e.status===0)setUncertain(true);}
   finally{setBusy(false);}
  }}>Revoke</button></li>)}</ul>}
 </section>
}
