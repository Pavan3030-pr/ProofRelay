import {HandoverWorkspace} from './HandoverWorkspace';
import {Landing} from './Landing';
import {AccountSettings} from './AccountSettings';
import {createRoot} from 'react-dom/client';
import {useEffect,useState} from 'react';
import {session,organizations,members,createMember,removeMember,ApiError,type Session,type Organization,type Member} from './api';
import './style.css';
import {Brand,Status} from './components';
function App(){
 const [view,setView]=useState<'directory'|'handovers'|'account'>('handovers');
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
 try{const s=await session();setUser(s);const list=await organizations();setOrgs(list);setSelected(list[0]?.organizationId??'');if(list[0]?.role!=='ADMIN')setView('handovers');}
 catch(e){if(e instanceof ApiError&&e.status===401)setUser(null);else setError('Unable to connect to the workspace. Please retry.');}
 finally{setBusy(false);}
 }
 useEffect(()=>{void load();},[]);
 useEffect(()=>{let current=true;setPeople([]);setDirectoryError('');setDirectoryBusy(false);
 if(active?.role==='ADMIN'){setDirectoryBusy(true);members(active.organizationId).then(data=>{if(current)setPeople(data);}).catch(()=>{if(current)setDirectoryError('Unable to load members.');}).finally(()=>{if(current)setDirectoryBusy(false);});}
 return()=>{current=false;};},[selected,active?.role]);
 return <main className={!busy&&!user&&!error?"public-site":undefined}><header><Brand/>{!busy&&!user&&!error&&<nav className="public-navigation" aria-label="Product navigation"><a href="#handover-standard">How it works</a><a href="/login">Sign in</a></nav>}{user&&<form method="post" action="/logout"><input type="hidden" name="_csrf" value={user.csrfToken}/><button>Sign out</button></form>}</header>
 {busy?<section role="status">Connecting to workspace…</section>:error?<section role="alert"><h1>Connection unavailable</h1><p>{error}</p><button onClick={()=>void load()}>Retry connection</button></section>:!user?<Landing/>:<div className="workspace"><aside className="workspace-sidebar"><p className="eyebrow">Your organization</p><label htmlFor="organization">Organization</label><select id="organization" disabled={saving} value={selected} onChange={e=>{setSelected(e.target.value);setNotice('');if(view==='directory'&&orgs.find(o=>o.organizationId===e.target.value)?.role!=='ADMIN')setView('handovers')}}>{orgs.map(o=><option key={o.organizationId} value={o.organizationId}>{o.name}</option>)}</select>{active&&<p className="organization-full-name">{active.name}</p>}<nav aria-label="Workspace navigation"><p className="nav-label">Operations</p><button className="nav-action" aria-current={view==='handovers'?'page':undefined} disabled={saving} onClick={()=>setView('handovers')}>Handovers</button>{active?.role==='ADMIN'&&<><p className="nav-label">Administration</p><button className="nav-action" disabled={saving} onClick={()=>setView('directory')} aria-current={view==='directory'?'page':undefined}><span aria-hidden="true">▤</span>&nbsp; Member directory</button></>}<p className="nav-label">Account</p><button className="nav-action" aria-current={view==='account'?'page':undefined} disabled={saving} onClick={()=>setView('account')}>Account security</button></nav><div className="sidebar-account"><span className="account-avatar" aria-hidden="true">{user.email.slice(0,1).toUpperCase()}</span><div><strong>Signed in</strong><p className="muted">{user.email}</p></div></div></aside>{view==='account'?<AccountSettings user={user}/>:view==='handovers'&&active?<HandoverWorkspace key={active.organizationId} organization={active.organizationId} user={user}/>:<section id="directory" className="directory-content"><p className="breadcrumb">Workspace <span aria-hidden="true">/</span> Administration</p><p className="eyebrow">Organization access</p><h1>{active?.name ?? 'Member directory'}</h1>{!active?<p>No organization membership is assigned to your account.</p>:<><div className="directory-intro"><p>Manage team access and organization responsibilities.</p><span className="role-label">Current role: <strong>{active.role}</strong></span></div>{active.role!=='ADMIN'?<p>The member directory is restricted to administrators.</p>:directoryBusy?<Status>Loading members…</Status>:directoryError?<Status error>{directoryError}</Status>:people.length===0?<p>No active members.</p>:<table><thead><tr><th scope="col">Email</th><th scope="col">Role</th><th scope="col">Actions</th></tr></thead><tbody>{people.map(p=><tr key={p.accountId}><td>{p.email}</td><td>{p.role}</td><td>{p.role!=='ADMIN'&&<button disabled={saving} onClick={()=>setPendingRemoval(p)}>Remove</button>}</td></tr>)}</tbody></table>}{active.role==='ADMIN'&&<form className="member-form" onSubmit={async e=>{e.preventDefault();if(!user||!active)return;const form=e.currentTarget;const data=new FormData(form);setSaving(true);setNotice('');try{await createMember(active.organizationId,user,{email:String(data.get('email')),password:String(data.get('password')),role:String(data.get('role'))});form.reset();setPeople(await members(active.organizationId));setNotice('Member created.');}catch(e){setNotice(e instanceof Error?e.message:'Creation failed.');}finally{setSaving(false);}}}><h2>Add a member</h2><label>Email<input name="email" type="email" required maxLength={254}/></label><label>Initial password<input name="password" type="password" required minLength={12} autoComplete="new-password"/></label><label>Role<select name="role"><option>TECHNICIAN</option><option>SUPERVISOR</option></select></label><button disabled={saving}>{saving?'Saving…':'Add member'}</button><p role="status" aria-live="polite">{notice}</p></form>}</>}</section>}</div>}
 {pendingRemoval&&<dialog ref={node=>{if(node&&!node.open)node.showModal();}} onCancel={()=>setPendingRemoval(null)} aria-labelledby="remove-title"><h2 id="remove-title">Remove member?</h2><p>{pendingRemoval.email} will lose access to this organization.</p><button disabled={saving} onClick={()=>setPendingRemoval(null)}>Cancel</button> <button disabled={saving} onClick={async()=>{if(!user||!active)return;setSaving(true);try{await removeMember(active.organizationId,pendingRemoval.accountId,user);setPeople(await members(active.organizationId));setNotice("Member removed.");setPendingRemoval(null);}catch(e){setNotice(e instanceof Error?e.message:"Removal failed.");setPendingRemoval(null);}finally{setSaving(false);}}}>Confirm removal</button></dialog>}</main>;
}
createRoot(document.getElementById('root')!).render(<App/>);
