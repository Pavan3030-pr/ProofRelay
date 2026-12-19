import {createRoot} from 'react-dom/client';
import {useEffect,useState} from 'react';
import {session,organizations,members,createMember,removeMember,ApiError,type Session,type Organization,type Member} from './api';
import './style.css';
import {Brand,Status} from './components';
function App(){
 const [user,setUser]=useState<Session|null>(null);
 const [orgs,setOrgs]=useState<Organization[]>([]);
 const [selected,setSelected]=useState('');
 const [people,setPeople]=useState<Member[]>([]);
 const [busy,setBusy]=useState(true);
 const [error,setError]=useState('');
 const [directoryBusy,setDirectoryBusy]=useState(false);
 const [directoryError,setDirectoryError]=useState('');
 const [saving,setSaving]=useState(false);
 const [notice,setNotice]=useState('');
 const [pendingRemoval,setPendingRemoval]=useState<Member|null>(null);
 const active=orgs.find(o=>o.organizationId===selected);
 async function load(){
 setBusy(true);setError('');
 try{const s=await session();setUser(s);const list=await organizations();setOrgs(list);setSelected(list[0]?.organizationId??'');}
 catch(e){if(e instanceof ApiError&&e.status===401)setUser(null);else setError('Unable to connect to the workspace. Please retry.');}
 finally{setBusy(false);}
 }
 useEffect(()=>{void load();},[]);
 useEffect(()=>{let current=true;setPeople([]);setDirectoryError('');setDirectoryBusy(false);
 if(active?.role==='ADMIN'){setDirectoryBusy(true);members(active.organizationId).then(data=>{if(current)setPeople(data);}).catch(()=>{if(current)setDirectoryError('Unable to load members.');}).finally(()=>{if(current)setDirectoryBusy(false);});}
 return()=>{current=false;};},[selected,active?.role]);
 return <main><header><Brand/>{user&&<form method="post" action="/logout"><input type="hidden" name="_csrf" value={user.csrfToken}/><button>Sign out</button></form>}</header>
 {busy?<section role="status">Connecting to workspace…</section>:error?<section role="alert"><h1>Connection unavailable</h1><p>{error}</p><button onClick={()=>void load()}>Retry connection</button></section>:!user?<div className="landing"><section className="welcome"><p className="eyebrow">Operational handover assurance</p><h1>Every transfer of responsibility needs proof.</h1><p>ProofRelay is designed for property maintenance teams that need clear evidence, accountable ownership and explicit acceptance of completed work.</p><a className="primary" href="/login">Sign in to workspace</a><p className="muted">For authorized organization members.</p></section><section className="process" aria-labelledby="process-title"><p className="eyebrow">The handover standard</p><h2 id="process-title">A clear chain of responsibility.</h2><ol><li><strong>Prepare</strong><p>Define the work and the evidence required for a complete handover.</p></li><li><strong>Review</strong><p>The receiving team checks the evidence and identifies missing information.</p></li><li><strong>Accept</strong><p>Responsibility transfers only after explicit acceptance.</p></li></ol><p className="muted">Product workflow under development. Organization access is available in the current foundation.</p></section><footer>ProofRelay · Operational accountability</footer></div>:<div className="workspace"><aside><p className="eyebrow">Workspace</p><label htmlFor="organization">Organization</label><select id="organization" disabled={saving} value={selected} onChange={e=>setSelected(e.target.value)}>{orgs.map(o=><option key={o.organizationId} value={o.organizationId}>{o.name}</option>)}</select><p className="muted">{user.email}</p></aside><section><p className="eyebrow">Organization access</p><h1>{active?.name ?? 'Member directory'}</h1>{!active?<p>No organization membership is assigned to your account.</p>:<><p>Current role: <strong>{active.role}</strong></p>{active.role!=='ADMIN'?<p>The member directory is restricted to administrators.</p>:directoryBusy?<Status>Loading members…</Status>:directoryError?<Status error>{directoryError}</Status>:people.length===0?<p>No active members.</p>:<table><thead><tr><th scope="col">Email</th><th scope="col">Role</th><th scope="col">Actions</th></tr></thead><tbody>{people.map(p=><tr key={p.accountId}><td>{p.email}</td><td>{p.role}</td><td>{p.role!=='ADMIN'&&<button disabled={saving} onClick={()=>setPendingRemoval(p)}>Remove</button>}</td></tr>)}</tbody></table>}{active.role==='ADMIN'&&<form className="member-form" onSubmit={async e=>{e.preventDefault();if(!user||!active)return;const form=e.currentTarget;const data=new FormData(form);setSaving(true);setNotice('');try{await createMember(active.organizationId,user,{email:String(data.get('email')),password:String(data.get('password')),role:String(data.get('role'))});form.reset();setPeople(await members(active.organizationId));setNotice('Member created.');}catch(e){setNotice(e instanceof Error?e.message:'Creation failed.');}finally{setSaving(false);}}}><h2>Add a member</h2><label>Email<input name="email" type="email" required maxLength={254}/></label><label>Initial password<input name="password" type="password" required minLength={12} autoComplete="new-password"/></label><label>Role<select name="role"><option>TECHNICIAN</option><option>SUPERVISOR</option></select></label><button disabled={saving}>{saving?'Saving…':'Add member'}</button><p role="status" aria-live="polite">{notice}</p></form>}</>}</section></div>}
 {pendingRemoval&&<dialog ref={node=>{if(node&&!node.open)node.showModal();}} onCancel={()=>setPendingRemoval(null)} aria-labelledby="remove-title"><h2 id="remove-title">Remove member?</h2><p>{pendingRemoval.email} will lose access to this organization.</p><button disabled={saving} onClick={()=>setPendingRemoval(null)}>Cancel</button> <button disabled={saving} onClick={async()=>{if(!user||!active)return;setSaving(true);try{await removeMember(active.organizationId,pendingRemoval.accountId,user);setPeople(await members(active.organizationId));setNotice("Member removed.");setPendingRemoval(null);}catch(e){setNotice(e instanceof Error?e.message:"Removal failed.");setPendingRemoval(null);}finally{setSaving(false);}}}>Confirm removal</button></dialog>}</main>;
}
createRoot(document.getElementById('root')!).render(<App/>);
