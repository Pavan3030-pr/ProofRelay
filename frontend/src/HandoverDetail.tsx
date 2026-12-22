import {useEffect,useState} from 'react';
import {request,type Session,ApiError} from './api';
import {Deadline} from './deadline';
type Evidence={id:string;filename:string;digest:string;bytes:number;uploadedAt:string};
type Requirement={id:string;description:string;evidence:Evidence|null};
type Event={sequence:number;actor:string;action:string;detail:string;at:string;evidenceId:string|null};
type Detail={id:string;title:string;sender:string;receiver:string;status:string;owner:string;version:number;updatedAt:string;acceptanceTarget:string|null;deadlineState:string;requirements:Requirement[];events:Event[]};
const statuses:Record<string,string>={DRAFT:'Draft',OFFERED:'Awaiting acceptance',ACCEPTED:'Accepted',RETURNED:'Returned for correction',CANCELLED:'Cancelled'};
const actions:Record<string,string>={CREATED:'Draft created',EVIDENCE_ATTACHED:'Evidence attached',OFFERED:'Offered for acceptance',RETURNED:'Returned for correction',ACCEPTED:'Responsibility accepted',CANCELLED:'Handover cancelled'};
const time=(value:string)=>new Date(value).toLocaleString(undefined,{dateStyle:'medium',timeStyle:'short'});
export function HandoverDetail({organization,id,user,onClose}:{organization:string;id:string;user:Session;onClose:()=>void}){
 const base='/api/organizations/'+encodeURIComponent(organization)+'/handovers/'+encodeURIComponent(id);
 const [cancelReason,setCancelReason]=useState('');
 const [refreshRequired,setRefreshRequired]=useState(false),[sessionExpired,setSessionExpired]=useState(false);
 const [record,setRecord]=useState<Detail|null>(null),[busy,setBusy]=useState(false),[loading,setLoading]=useState(true),[error,setError]=useState(''),[notice,setNotice]=useState(''),[reason,setReason]=useState(''),[retry,setRetry]=useState(0),[confirmation,setConfirmation]=useState<'offer'|'accept'|null>(null);
 useEffect(()=>{let live=true;setLoading(true);setError('');request<Detail>(base).then(d=>{if(live){setRecord(d);setRefreshRequired(false);setSessionExpired(false)}}).catch(e=>{if(live){setRefreshRequired(true);setSessionExpired(e instanceof ApiError&&e.status===401);setError(e instanceof Error?e.message:'Unable to load handover.')}}).finally(()=>{if(live)setLoading(false)});return()=>{live=false}},[base,retry]);
 async function mutate(path:string,init:RequestInit,message:string){
  setBusy(true);setError('');setNotice('');
  try{const next=await request<Detail>(base+path,init);setRecord(next);setNotice(message);setReason('');setCancelReason('');return true;}
  catch(e){setError(e instanceof ApiError?e.message:'Unable to complete your action.');if(e instanceof ApiError&&(e.status===0||e.status===401||e.status===409)){setRefreshRequired(true);setSessionExpired(e.status===401)}return false;}
  finally{setBusy(false);setConfirmation(null)}
 }
 function act(action:string){
  if(!record||refreshRequired||sessionExpired)return;
  const versions={version:record.version,action,reason:action==='return'?reason:action==='cancel'?cancelReason:undefined};
  void mutate('/actions',{method:'POST',headers:{'Content-Type':'application/json',[user.csrfHeader]:user.csrfToken},body:JSON.stringify(versions)},action==='accept'?'Responsibility transferred.':action==='return'?'Returned to the current owner.':action==='cancel'?'Handover cancelled; ownership stays with the sender.':'Handover offered to the receiver.');
 }
 const editable=!refreshRequired&&!sessionExpired&&!!record&&record.sender===user.email&&['DRAFT','RETURNED'].includes(record.status);
 const reviewer=!refreshRequired&&!sessionExpired&&!!record&&record.receiver===user.email&&record.status==='OFFERED';
 const ready=record?.requirements.filter(r=>r.evidence).length??0;
 return <article className="detail-panel" aria-label="Handover detail">
  <div className="detail-nav"><button onClick={onClose} disabled={busy}>← Back to register</button><div className="detail-actions">{record?.status==='ACCEPTED'&&<a className="receipt-download" href={base+'/receipt'} download>Download acceptance receipt ↓</a>}<button disabled={busy||loading} onClick={()=>setRetry(n=>n+1)}>Refresh record</button></div></div>
  {error&&<p className="detail-message" role="alert">{error} {sessionExpired?<a href="/login">Sign in again</a>:<button disabled={busy||loading} onClick={()=>setRetry(n=>n+1)}>Reload</button>}</p>}
  {notice&&<p className="detail-message" role="status">{notice}</p>}
  {loading?<p role="status">Loading handover…</p>:record&&<>
  <div className="detail-heading"><div><p className="eyebrow">Transfer record</p><h2>{record.title}</h2><p className="muted">Updated {time(record.updatedAt)} · Revision {record.version}</p></div><span className={'detail-state handover-status status-'+record.status.toLowerCase()}>{statuses[record.status]}</span></div>
  <div className="ownership-strip"><div><span>{record.status==='ACCEPTED'?'Previous owner':'Current owner'}</span><strong>{record.sender}</strong></div><div className="ownership-arrow" aria-hidden="true">→</div><div className={record.status==='ACCEPTED'?'accepted-owner':''}><span>{record.status==='ACCEPTED'?'Current owner':'Proposed receiver'}</span><strong>{record.receiver}</strong></div><p>{record.status==='ACCEPTED'?'The receiver accepted the transfer. This record is locked.':record.status==='CANCELLED'?'This transfer was cancelled. Ownership did not change.':'Responsibility stays with the sender until the receiver accepts.'}</p></div>
  <div className="detail-target"><strong>Acceptance target</strong><Deadline value={record.acceptanceTarget} state={record.deadlineState}/>{record.deadlineState==='OVERDUE'&&<span>Still owned by the sender until acceptance.</span>}</div>
  <div className="detail-grid"><div className="detail-evidence">
   <div className="detail-section-heading"><div><h3>Required evidence</h3><p>{ready} of {record.requirements.length} requirements attached</p></div><progress aria-label="Evidence completeness" max={record.requirements.length} value={ready}/></div>
   <ul className="evidence-list">{record.requirements.map((r,i)=><li key={r.id}><div className="requirement-heading"><strong>{r.description}</strong><span className={r.evidence?'evidence-ready':'evidence-missing'}>{r.evidence?'Attached':'Missing'}</span></div>
    {r.evidence&&<div className="file-summary"><a href={base+'/evidence/'+r.evidence.id} download>{r.evidence.filename} ↓</a><span>{Math.max(1,Math.round(r.evidence.bytes/1024))} KB · {time(r.evidence.uploadedAt)}</span><details><summary>SHA-256 fingerprint</summary><code>{r.evidence.digest}</code></details></div>}
    {editable&&<form className="evidence-upload" onSubmit={async e=>{e.preventDefault();if(!record)return;const form=e.currentTarget;const data=new FormData(form);const file=data.get('file');if(!(file instanceof File)||file.size<1||file.size>1048576){setError('Choose a file between 1 byte and 1 MiB.');return}data.append('version',String(record.version));if(await mutate('/requirements/'+r.id+'/evidence',{method:'POST',headers:{[user.csrfHeader]:user.csrfToken},body:data},'Evidence attached.'))form.reset();}}>
     <label htmlFor={'proof-'+r.id}>File for requirement {i+1}</label><input id={'proof-'+r.id} name="file" type="file" accept=".pdf,.png,.jpg,.jpeg,.txt,.csv" required disabled={busy}/><button disabled={busy} type="submit">{r.evidence?'Replace evidence':'Attach evidence'}</button>
    </form>}</li>)}</ul>
   {editable&&<p className="muted">PDF, PNG, JPG, TXT or CSV · Up to 1 MiB each. Files are stored as downloads, not opened automatically.</p>}
   <div className="decision-panel"><h3>{reviewer?'Review and decide':editable?'Ready for review?':'Transfer checkpoint'}</h3>
    {refreshRequired?<p>Refresh the current record before making another decision.</p>:editable?<><p>{ready===record.requirements.length?'All evidence is attached. Offer the handover for the receiver to review.':'Attach each required file before offering this handover.'}</p><button className="primary" disabled={busy||ready!==record.requirements.length} onClick={()=>setConfirmation('offer')}>Offer for acceptance</button></>:reviewer?<><p>Open each evidence file, confirm the work and decide whether to take responsibility.</p><button className="primary" disabled={busy} onClick={()=>setConfirmation('accept')}>Accept responsibility</button><form className="return-form" onSubmit={e=>{e.preventDefault();act('return')}}><label htmlFor="correction-reason">Correction reason</label><textarea id="correction-reason" value={reason} onChange={e=>setReason(e.target.value)} maxLength={500} rows={3} required placeholder="Describe what must be corrected." disabled={busy}/><button disabled={busy||!reason.trim()}>Return for correction</button></form></>:<p>{record.status==='ACCEPTED'?'Accepted. No further changes are allowed.':record.status==='CANCELLED'?'Cancelled. No further changes are allowed.':record.status==='OFFERED'?'Waiting for the designated receiver to accept or return this record.':'Only the sender can attach evidence and offer this handover.'}</p>}
   {!refreshRequired&&!sessionExpired&&record.sender===user.email&&!['ACCEPTED','CANCELLED'].includes(record.status)&&<details className="cancel-transfer"><summary>Cancel this handover</summary><form className="return-form" onSubmit={e=>{e.preventDefault();act('cancel')}}><label htmlFor="cancel-reason">Cancellation reason</label><textarea id="cancel-reason" maxLength={500} rows={2} required value={cancelReason} onChange={e=>setCancelReason(e.target.value)} disabled={busy}/><button disabled={busy||!cancelReason.trim()}>Confirm cancellation</button></form></details>}
   </div>
  </div><aside className="audit-panel"><h3>Activity history</h3><p className="muted">Recorded decisions and evidence revisions.</p><ol>{record.events.map(event=><li key={event.sequence}><strong>{actions[event.action]??event.action}</strong><span>{event.actor}</span><time dateTime={event.at}>{time(event.at)}</time>{event.detail&&<p>{event.detail}</p>}{event.evidenceId&&<a href={base+'/evidence/'+event.evidenceId} download>Download recorded revision ↓</a>}</li>)}</ol></aside></div>
  </>}
  {confirmation&&<dialog className="transfer-dialog" ref={node=>{if(node&&!node.open)node.showModal()}} onCancel={()=>setConfirmation(null)} aria-labelledby="transfer-confirm"><h2 id="transfer-confirm">{confirmation==='accept'?'Accept responsibility?':'Offer this handover?'}</h2><p>{confirmation==='accept'?'You will become the current owner. This action locks the record.':'The receiver will be asked to review the evidence. You retain responsibility until they accept.'}</p><div className="dialog-actions"><button disabled={busy} onClick={()=>setConfirmation(null)}>Cancel</button><button className="primary" disabled={busy} onClick={()=>act(confirmation)}>{busy?'Saving…':'Confirm '+confirmation}</button></div></dialog>}
 </article>
}
