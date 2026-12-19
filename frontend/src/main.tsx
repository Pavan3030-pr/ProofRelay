import {createRoot} from 'react-dom/client';
import {useEffect,useState} from 'react';
import {session,organizations,members,createMember,removeMember,ApiError,type Session,type Organization,type Member} from './api';
import './style.css';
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
 return <main><header><a className="brand" href="/">ProofRelay<span>Operations assurance</span></a>{user&&<form method="post" action="/logout"><input type="hidden" name="_csrf" value={user.csrfToken}/><button>Sign out</button></form>}</header>
 {busy?<section role="status">Connecting to workspace…</section>:error?<section role="alert"><h1>Connection unavailable</h1><p>{error}</p><button onClick={()=>void load()}>Retry connection</button></section>:!user?<section className="welcome"><p className="eyebrow">Evidence-backed handovers</p><h1>Transfer responsibility, not uncertainty.</h1><p>Access your organization to manage operational accountability.</p><a className="primary" href="/login">Sign in to workspace</a></section>:<div className="workspace"><aside><p className="eyebrow">Workspace</p><label htmlFor="organization">Organization</label><select id="organization" value={selected} onChange={e=>setSelected(e.target.value)}>{orgs.map(o=><option key={o.organizationId} value={o.organizationId}>{o.name}</option>)}</select><p className="muted">{user.email}</p></aside><section><p className="eyebrow">Organization access</p><h1>{active?.name ?? 'Member directory'}</h1>{!active?<p>No organization membership is assigned to your account.</p>:<><p>Current role: <strong>{active.role}</strong></p>{active.role!=='ADMIN'?<p>The member directory is restricted to administrators.</p>:directoryBusy?<p role="status">Loading members…</p>:directoryError?<p role="alert">{directoryError}</p>:people.length===0?<p>No active members.</p>:<table><thead><tr><th scope="col">Email</th><th scope="col">Role</th><th scope="col">Actions</th></tr></thead><tbody>{people.map(p=><tr key={p.email}><td>{p.email}</td><td>{p.role}</td><td>{p.role!=='ADMIN'&&<button disabled={saving} onClick={async()=>{if(!user||!active||!window.confirm('Remove '+p.email+' from this organization?'))return;setSaving(true);setNotice('');try{await removeMember(active.organizationId,p.accountId,user);setPeople(await members(active.organizationId));setNotice('Member removed.');}catch(e){setNotice(e instanceof Error?e.message:'Removal failed.');}finally{setSaving(false);}}}>Remove</button>}</td></tr>)}</tbody></table>}{active.role==='ADMIN'&&<form className="member-form" onSubmit={async e=>{e.preventDefault();if(!user||!active)return;const form=e.currentTarget;const data=new FormData(form);setSaving(true);setNotice('');try{await createMember(active.organizationId,user,{email:String(data.get('email')),password:String(data.get('password')),role:String(data.get('role'))});form.reset();setPeople(await members(active.organizationId));setNotice('Member created.');}catch(e){setNotice(e instanceof Error?e.message:'Creation failed.');}finally{setSaving(false);}}}><h2>Add a member</h2><label>Email<input name="email" type="email" required maxLength={254}/></label><label>Initial password<input name="password" type="password" required minLength={12} autoComplete="new-password"/></label><label>Role<select name="role"><option>TECHNICIAN</option><option>SUPERVISOR</option></select></label><button disabled={saving}>{saving?'Saving…':'Add member'}</button><p role="status">{notice}</p></form>}</>}</section></div>}
 </main>;
}
createRoot(document.getElementById('root')!).render(<App/>);
