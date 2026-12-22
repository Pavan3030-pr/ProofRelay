import {useEffect,useState} from 'react';
import {ApiError,request,type Session} from './api';
import {useEditState,useScreenFocus,type EditState} from './navigation';

export type EvidenceStandard={id:string;name:string;description:string;requirements:string[];createdAt:string;archivedAt:string|null};
export const standardsPath=(org:string)=>'/api/organizations/'+encodeURIComponent(org)+'/handover-standards';
const date=(value:string)=>new Date(value).toLocaleDateString(undefined,{dateStyle:'medium'});

export function HandoverStandards({organization,user,onEditState}:{organization:string;user:Session;onEditState:(state:EditState)=>void}){
 const base=standardsPath(organization);
 const [rows,setRows]=useState<EvidenceStandard[]>([]),[loading,setLoading]=useState(true),[loadError,setLoadError]=useState(''),[retry,setRetry]=useState(0);
 const [name,setName]=useState(''),[description,setDescription]=useState(''),[requirements,setRequirements]=useState(['']);
 const [showForm,setShowForm]=useState(false),[showArchived,setShowArchived]=useState(false),[saving,setSaving]=useState(false),[error,setError]=useState(''),[notice,setNotice]=useState(''),[pending,setPending]=useState<EvidenceStandard|null>(null),[uncertain,setUncertain]=useState(false);
 const [discard,setDiscard]=useState(false);
 const hasChanges=showForm&&!!(name.trim()||description.trim()||requirements.some(r=>r.trim()));
 useEditState(saving?'saving':showForm&&uncertain?'uncertain':hasChanges?'dirty':'clean',onEditState);
 const screen=useScreenFocus<HTMLElement>(showForm?'form':'list');
 const active=rows.filter(t=>!t.archivedAt),archived=rows.filter(t=>t.archivedAt);
 useEffect(()=>{const controller=new AbortController();setLoading(true);setLoadError('');
  request<EvidenceStandard[]>(base+'?includeArchived=true',{signal:controller.signal}).then(data=>{if(!controller.signal.aborted)setRows(data)}).catch(e=>{if(!controller.signal.aborted)setLoadError(e instanceof Error?e.message:'Standard library unavailable.')}).finally(()=>{if(!controller.signal.aborted)setLoading(false)});
  return()=>controller.abort();
 },[base,retry]);
 function begin(){setName('');setDescription('');setRequirements(['']);setShowForm(true);setError('');setNotice('');setUncertain(false)}
 function clone(t:EvidenceStandard){setName(t.name);setDescription(t.description);setRequirements([...t.requirements]);setShowForm(true);setError('');setNotice('');setUncertain(false)}
 async function save(){
  if(saving||uncertain)return;
  const normalized=requirements.map(r=>r.trim());
  if(!name.trim()||normalized.some(r=>!r)||new Set(normalized.map(r=>r.toLowerCase())).size!==normalized.length){setError('Provide a name and distinct, non-empty evidence requirements.');return}
  setSaving(true);setError('');setNotice('');
  try{const created=await request<EvidenceStandard>(base,{method:'POST',headers:{'Content-Type':'application/json',[user.csrfHeader]:user.csrfToken},body:JSON.stringify({name,description,requirements:normalized})});setRows(old=>[created,...old]);setShowForm(false);setNotice('Evidence standard created. It is available when preparing a handover.');setRetry(v=>v+1)}
  catch(e){setError(e instanceof Error?e.message:'Could not create the standard.');if(e instanceof ApiError&&e.status===0)setUncertain(true)}
  finally{setSaving(false)}
 }
 async function archive(){
  if(!pending||saving)return;
  setSaving(true);setError('');setNotice('');
  try{await request<void>(base+'/'+pending.id+'/archive',{method:'POST',headers:{[user.csrfHeader]:user.csrfToken}});setNotice('Standard archived. Existing handovers retain their requirements.');setPending(null);setRetry(v=>v+1)}
  catch(e){setError(e instanceof Error?e.message:'Could not archive.');setPending(null);setRetry(v=>v+1)}
  finally{setSaving(false)}
 }
 function closeForm(){setShowForm(false);setError('');setRetry(v=>v+1);setDiscard(false)}
 return <section className="directory-content standards-content" ref={screen}>
  <p className="breadcrumb">Workspace / Administration</p>
  <div className="standards-heading"><div><h1>Evidence standards</h1><p>Define reusable checklists for recurring handovers. The server copies the required evidence into each new record.</p></div>{!showForm&&<button className="primary" onClick={begin}>Create standard</button>}</div>
  <p role="status" className="standards-notice">{notice}</p>
  {error&&!showForm&&<p role="alert">{error}</p>}
  {showForm?<form className="standard-form" onSubmit={e=>{e.preventDefault();void save()}}>
   <h2>New evidence standard</h2><p className="muted">Standards cannot be edited after publication. Archive an outdated standard and create a replacement so history stays accurate.</p>
   <label>Standard name<input required maxLength={100} value={name} disabled={saving||uncertain} onChange={e=>setName(e.target.value)} placeholder="e.g. Pump maintenance v1"/></label>
   <label>Purpose (optional)<textarea rows={2} maxLength={500} value={description} disabled={saving||uncertain} onChange={e=>setDescription(e.target.value)} placeholder="When this checklist should be used"/></label>
   <div className="standard-requirements"><h3>Required evidence</h3>
    {requirements.map((r,i)=><div key={i} className="requirement-row"><label>Checklist item {i+1}<input required maxLength={300} value={r} disabled={saving||uncertain} onChange={e=>setRequirements(old=>old.map((v,j)=>j===i?e.target.value:v))}/></label>{requirements.length>1&&<button type="button" disabled={saving||uncertain} aria-label={'Remove checklist item '+(i+1)} onClick={()=>setRequirements(old=>old.filter((_,j)=>j!==i))}>Remove</button>}</div>)}
    <button type="button" disabled={saving||uncertain||requirements.length>=20} onClick={()=>setRequirements(old=>[...old,''])}>+ Add checklist item</button>
   </div>
   {error&&<p role="alert">{error}{uncertain?' Close the form and refresh the library to confirm the outcome before creating another standard.':''}</p>}
   <div className="standard-actions"><button type="button" disabled={saving} onClick={()=>hasChanges&&!uncertain?setDiscard(true):closeForm()}>Cancel</button><button className="primary" disabled={saving||uncertain}>{saving?'Publishing…':'Publish standard'}</button></div>
  </form>:<><div className="standard-list-heading"><h2>{showArchived?'Archived standards':'Active standards'} <span className="standard-count">{showArchived?archived.length:active.length}</span></h2><div className="standard-actions"><button aria-pressed={showArchived} onClick={()=>setShowArchived(v=>!v)}>{showArchived?'Show active':'Show archived'}</button><button disabled={loading} onClick={()=>setRetry(v=>v+1)}>Refresh library</button></div></div>
   {loading?<p role="status">Loading evidence standards…</p>:loadError?<p role="alert">{loadError} <button onClick={()=>setRetry(v=>v+1)}>Retry</button></p>:(showArchived?archived:active).length===0?<div className="standards-empty"><h3>{showArchived?'No archived standards':'No team standards yet'}</h3><p>{showArchived?'Archived standards remain available for historical records.':'Create the checklist your team uses for repeat maintenance, inspections or shift handovers.'}</p>{!showArchived&&<button onClick={begin}>Create your first standard</button>}</div>:<ul className="standards-list">{(showArchived?archived:active).map(t=><li key={t.id} className="standard-item"><div className="standard-item-heading"><div><h3>{t.name}</h3><p className="muted">{t.archivedAt?'Archived '+date(t.archivedAt):'Published '+date(t.createdAt)} · {t.requirements.length} required {t.requirements.length===1?'item':'items'}</p></div><div className="standard-actions"><button onClick={()=>clone(t)}>Use as starting point</button>{!t.archivedAt&&<button onClick={()=>{setPending(t);setError('')}}>Archive standard</button>}</div></div>{t.description&&<p>{t.description}</p>}<ol>{t.requirements.map(r=><li key={r}>{r}</li>)}</ol></li>)}</ul>}
  </>}
  {discard&&<dialog className="transfer-dialog" ref={node=>{if(node&&!node.open)node.showModal()}} onCancel={()=>setDiscard(false)} aria-labelledby="standard-discard"><h2 id="standard-discard">Discard unpublished standard?</h2><p>Your checklist changes will be lost.</p><div className="dialog-actions"><button onClick={()=>setDiscard(false)}>Keep editing</button><button className="primary" onClick={closeForm}>Discard standard</button></div></dialog>}
  {pending&&<dialog className="transfer-dialog" ref={node=>{if(node&&!node.open)node.showModal()}} aria-labelledby="archive-standard-title" onCancel={e=>{e.preventDefault();if(!saving)setPending(null)}}><h2 id="archive-standard-title">Archive this standard?</h2><p>New handovers cannot use <strong>{pending.name}</strong>. Existing records and acceptance receipts will not change.</p><div className="dialog-actions"><button disabled={saving} onClick={()=>setPending(null)}>Cancel</button><button className="primary" disabled={saving} onClick={()=>void archive()}>{saving?'Archiving…':'Confirm archive'}</button></div></dialog>}
 </section>
}
