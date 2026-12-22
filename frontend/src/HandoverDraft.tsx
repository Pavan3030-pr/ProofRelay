import {request,ApiError,type Session} from './api';
import {useEffect,useState} from 'react';
import {deadlineTime} from './deadline';
import {useEditState,useScreenFocus,type EditState} from './navigation';
import {standardsPath,type EvidenceStandard} from './HandoverStandards';

export function HandoverDraft({onClose,onSaved,organization,user,onEditState}:{onClose:()=>void;onSaved:()=>void;organization:string;user:Session;onEditState:(state:EditState)=>void}){
 const [participants,setParticipants]=useState<{email:string}[]>([]),[participantsLoading,setParticipantsLoading]=useState(true),[participantsError,setParticipantsError]=useState(false);
 const [standards,setStandards]=useState<EvidenceStandard[]>([]),[standardsLoading,setStandardsLoading]=useState(true),[standardsError,setStandardsError]=useState(''),[standardId,setStandardId]=useState(''),[standardsRetry,setStandardsRetry]=useState(0);
 useEffect(()=>{let live=true;request<{email:string}[]>('/api/organizations/'+encodeURIComponent(organization)+'/participants').then(list=>{if(live)setParticipants(list)}).catch(()=>{if(live)setParticipantsError(true)}).finally(()=>{if(live)setParticipantsLoading(false)});return()=>{live=false}},[organization]);
 useEffect(()=>{const controller=new AbortController();setStandardsLoading(true);setStandardsError('');
  request<EvidenceStandard[]>(standardsPath(organization),{signal:controller.signal}).then(list=>{if(!controller.signal.aborted)setStandards(list)}).catch(e=>{if(!controller.signal.aborted)setStandardsError(e instanceof Error?e.message:'Standards unavailable.')}).finally(()=>{if(!controller.signal.aborted)setStandardsLoading(false)});
  return()=>controller.abort();
 },[organization,standardsRetry]);
 const [saving,setSaving]=useState(false),[error,setError]=useState(''),[uncertain,setUncertain]=useState(false),[discard,setDiscard]=useState(false);
 const [title,setTitle]=useState(''),[site,setSite]=useState(''),[context,setContext]=useState(''),[receiver,setReceiver]=useState(''),[target,setTarget]=useState(''),[requirements,setRequirements]=useState([{id:1,text:''}]),[review,setReview]=useState(false);
 const standard=standards.find(t=>t.id===standardId),baseline=standard?.requirements??[],combined=[...baseline,...requirements.map(r=>r.text.trim())];
 function selectStandard(id:string){setStandardId(id);setRequirements(old=>{const populated=old.filter(r=>r.text.trim());return id?populated:(populated.length?populated:[{id:1,text:''}])});setError('')}
 const hasChanges=!!(title.trim()||site.trim()||context.trim()||receiver.trim()||target||standardId||requirements.some(r=>r.text.trim()));
 useEditState(saving?'saving':uncertain?'uncertain':hasChanges?'dirty':'clean',onEditState);
 const screen=useScreenFocus<HTMLDivElement>(review?'review':'prepare');
 return <div className="draft-panel" ref={screen}>
  <div className="draft-top"><div><p className="eyebrow">Prepare / Review</p><h2>{review?'Review your draft':'Prepare a handover'}</h2></div><button disabled={saving} onClick={()=>hasChanges&&!uncertain?setDiscard(true):onClose()}>Close draft</button></div>
  <p className="draft-note">Saving creates a draft in your organization. Responsibility remains with you until acceptance.</p>
  {review?<div className="draft-review"><h3>{title}</h3><p>Proposed receiver: {receiver}</p><p>Acceptance target: {target?deadlineTime(new Date(target).toISOString()):'Not scheduled'}</p>{site&&<p>Site or asset: {site}</p>}{context&&<div><h4>Work context</h4><p className="work-context-copy">{context}</p></div>}{standard&&<p>Evidence standard: <strong>{standard.name}</strong> (required items included)</p>}<h4>Evidence required</h4><ol>{combined.map((r,i)=><li key={i}>{r}</li>)}</ol><button disabled={saving||uncertain} onClick={()=>setReview(false)}>Edit draft</button> <button className="primary" disabled={saving||uncertain} onClick={async()=>{
    setSaving(true);setError('');
    try{await request('/api/organizations/'+encodeURIComponent(organization)+'/handovers',{method:'POST',headers:{'Content-Type':'application/json',[user.csrfHeader]:user.csrfToken},body:JSON.stringify({title,receiver,requirements:requirements.map(r=>r.text.trim()),acceptanceTarget:target?new Date(target).toISOString():null,standardId:standardId||null,site,workContext:context})});onSaved()}
    catch(e){setError(e instanceof Error?e.message:'Unable to save draft');if(e instanceof ApiError&&e.status===0)setUncertain(true);if(e instanceof ApiError&&e.status===409){setStandardsRetry(v=>v+1);setReview(false)}}
    finally{setSaving(false)}
  }}>{saving?'Saving…':'Save handover draft'}</button>{error&&<p role="alert">{error}{uncertain?' Close the draft and review the register before trying again.':''}</p>}</div>:<form onSubmit={e=>{
   e.preventDefault();setError('');
   if(receiver.trim().toLowerCase()===user.email.toLowerCase()){setError('Choose a receiver other than yourself.');return}
   if(standardId&&!standard){setError('Select an active evidence standard or start from scratch.');return}
   if(combined.length<1||combined.length>20||combined.some(r=>!r)){setError('Use 1–20 non-empty evidence requirements, including standard items.');return}
   if(new Set(combined.map(r=>r.toLowerCase())).size!==combined.length){setError('Use a distinct description for each evidence requirement, including standard items.');return}
   if(target&&!(new Date(target).getTime()>Date.now())){setError('Choose an acceptance target in the future.');return}
   if(title.trim()&&receiver.trim())setReview(true);else setError('Complete the title, receiver and evidence requirements.');
  }}>
  <fieldset><legend>Work and responsibility</legend>
   <label>Handover title<input required maxLength={160} value={title} onChange={e=>setTitle(e.target.value)} placeholder="e.g. Water pump maintenance"/></label>
   <label>Site or asset (optional)<input maxLength={160} value={site} onChange={e=>setSite(e.target.value)} placeholder="e.g. Building A / Pump P-04"/></label>
   <label>Work context (optional)<textarea rows={3} maxLength={1200} value={context} onChange={e=>setContext(e.target.value)} placeholder="What was done, what remains, and any precautions the receiver must know."/></label>
   <label>Proposed receiver email<input type="email" list="available-receivers" required maxLength={254} value={receiver} onChange={e=>setReceiver(e.target.value)}/><datalist id="available-receivers">{participants.map(p=><option key={p.email} value={p.email}/>)}</datalist></label>
   {participantsLoading?<p role="status">Loading eligible receivers…</p>:participantsError?<p role="alert">Receiver suggestions unavailable. Enter a known team member’s email.</p>:participants.length===0?<p>No other active members. Ask your administrator to add a receiver.</p>:<p>Choose an active organization member from the suggestions.</p>}
   <label>Acceptance target (optional)<input type="datetime-local" value={target} onChange={e=>setTarget(e.target.value)}/></label><p>Use your local time. The register flags overdue handovers without transferring ownership automatically.</p>
  </fieldset>
  <fieldset><legend>Evidence requirements</legend>
   <label htmlFor="evidence-standard-select">Evidence standard</label><select id="evidence-standard-select" value={standardId} onChange={e=>selectStandard(e.target.value)} disabled={standardsLoading}><option value="">Custom checklist</option>{standards.map(t=><option key={t.id} value={t.id}>{t.name}</option>)}{standardId&&!standard&&<option value={standardId}>Unavailable standard</option>}</select>
   {standardsLoading?<p role="status">Loading team standards…</p>:standardsError?<p role="alert">{standardsError} <button type="button" onClick={()=>setStandardsRetry(v=>v+1)}>Retry standards</button></p>:standards.length===0?<p>Use a custom checklist. Your administrator can publish reusable evidence standards.</p>:<p>Select a team standard or prepare a custom checklist.</p>}
   {standard&&<div className="baseline-requirements"><strong>{standard.name}</strong>{standard.description&&<p>{standard.description}</p>}<ol>{baseline.map(r=><li key={r}>{r}</li>)}</ol><p>Required by the standard. These items cannot be removed from this handover.</p></div>}
   {requirements.map((r,i)=><div className="requirement-row" key={r.id}><label>{standard?'Additional requirement '+(i+1):'Requirement '+(i+1)}<input required maxLength={300} value={r.text} onChange={e=>setRequirements(old=>old.map(x=>x.id===r.id?{...x,text:e.target.value}:x))}/></label>{(standard||requirements.length>1)&&<button type="button" aria-label={'Remove requirement '+(i+1)} onClick={()=>setRequirements(old=>old.filter(x=>x.id!==r.id))}>Remove</button>}</div>)}
   <button type="button" disabled={combined.length>=20} onClick={()=>setRequirements(old=>[...old,{id:Math.max(0,...old.map(x=>x.id))+1,text:''}])}>+ Add requirement</button>
  </fieldset>{error&&<p role="alert">{error}</p>}<button className="primary" type="submit">Review draft</button></form>}
  {discard&&<dialog className="transfer-dialog" ref={node=>{if(node&&!node.open)node.showModal()}} onCancel={()=>setDiscard(false)} aria-labelledby="discard-title"><h2 id="discard-title">Discard unsaved draft?</h2><p>Your work and evidence requirements have not been saved. You can continue editing or discard this draft.</p><div className="dialog-actions"><button onClick={()=>setDiscard(false)}>Keep editing</button><button className="primary" onClick={onClose}>Discard draft</button></div></dialog>}
 </div>
}
