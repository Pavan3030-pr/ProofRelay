import {useEffect,useState} from 'react';
import {HandoverDetail} from './HandoverDetail';
import {HandoverDraft} from './HandoverDraft';
import {Deadline,deadlineLabels} from './deadline';
import {useScreenFocus,type EditState} from './navigation';
import {ApiError,exportRegister,request,type Session} from './api';

type Queue='all'|'action'|'waiting'|'closed';
type RecordSummary={id:string;title:string;sender:string;receiver:string;status:string;owner:string;updatedAt:string;required:number;attached:number;queue:Exclude<Queue,'all'>;acceptanceTarget:string|null;deadlineState:string;site:string;standardName:string};
type RegisterPage={records:RecordSummary[];counts:Record<Queue,number>&{overdue:number};totalMatches:number;page:number;size:number};
const labels:Record<string,string>={DRAFT:'Draft',OFFERED:'Awaiting acceptance',ACCEPTED:'Accepted',RETURNED:'Returned for correction',CANCELLED:'Cancelled'};
const queues:{key:Queue;label:string}[]=[{key:'all',label:'All handovers'},{key:'action',label:'Needs your action'},{key:'waiting',label:'Waiting on others'},{key:'closed',label:'Closed'}];

export function HandoverWorkspace({organization,user,onEditState,onAddTeammates}:{organization:string;user:Session;onEditState:(state:EditState)=>void;onAddTeammates?:()=>void}){
 const [draft,setDraft]=useState(false),[selectedRecord,setSelectedRecord]=useState<string|null>(null);
 const [result,setResult]=useState<RegisterPage|null>(null),[loading,setLoading]=useState(true),[error,setError]=useState(''),[filter,setFilter]=useState('ALL'),[deadline,setDeadline]=useState('ALL'),[search,setSearch]=useState(''),[retry,setRetry]=useState(0),[queue,setQueue]=useState<Queue>('all'),[page,setPage]=useState(0);
 const [expired,setExpired]=useState(false),[exporting,setExporting]=useState(false),[exportError,setExportError]=useState('');
 const base='/api/organizations/'+encodeURIComponent(organization)+'/handovers/register';
 useEffect(()=>{
  const abort=new AbortController();
  setLoading(true);setError('');setExpired(false);setExportError('');
  const timer=window.setTimeout(()=>{
   const query=new URLSearchParams({queue,status:filter,deadline,search,page:String(page),size:'25'});
   request<RegisterPage>(base+'?'+query,{signal:abort.signal}).then(data=>{if(!abort.signal.aborted)setResult(data)}).catch(e=>{
    if(!abort.signal.aborted){setError(e instanceof ApiError?e.message:'We could not retrieve the organization’s handovers.');setExpired(e instanceof ApiError&&e.status===401);}
   }).finally(()=>{if(!abort.signal.aborted)setLoading(false)});
  },180);
  return()=>{window.clearTimeout(timer);abort.abort()};
 },[base,queue,filter,deadline,search,page,retry]);
 const reset=()=>{setSearch('');setFilter('ALL');setDeadline('ALL');setQueue('all');setPage(0)};
 const records=result?.records??[];
 const pages=Math.max(1,Math.ceil((result?.totalMatches??0)/(result?.size??25)));
 const screen=useScreenFocus<HTMLElement>(draft?'draft':selectedRecord??'register');
 return <section className="handover-content" ref={screen} tabIndex={-1}>
  <p className="breadcrumb">Workspace / Operations{selectedRecord?" / Transfer record":draft?" / Prepare handover":""}</p>
  {!draft&&!selectedRecord&&<div className="handover-heading"><div><h1>Handovers</h1><p>Track evidence readiness and who owns each transfer.</p></div><button className="primary" onClick={()=>setDraft(true)}>Prepare handover</button></div>}
  {(selectedRecord||draft)&&<h1 className="sr-only">{selectedRecord?"Handover record":"Handover preparation"}</h1>}
  {selectedRecord?<HandoverDetail key={selectedRecord} organization={organization} id={selectedRecord} user={user} onClose={()=>{setSelectedRecord(null);setRetry(n=>n+1)}}/>:draft?<HandoverDraft organization={organization} user={user} onEditState={onEditState} onClose={()=>setDraft(false)} onSaved={()=>{setDraft(false);reset();setRetry(n=>n+1)}}/>:<>
   {result&&!error&&<div className="queue-overview" role="group" aria-label="Filter organization handovers">{queues.map(q=><button key={q.key} className="queue-item" aria-pressed={queue===q.key} onClick={()=>{setQueue(q.key);setFilter('ALL');setDeadline('ALL');setPage(0)}}><span>{q.label}</span><strong>{result.counts[q.key]}</strong></button>)}</div>}
   {result&&!error&&result.counts.overdue>0&&<div className="deadline-alert"><strong>{result.counts.overdue} overdue {result.counts.overdue===1?'handover':'handovers'}</strong><span>Ownership stays with the sender until acceptance.</span><button onClick={()=>{setQueue('all');setFilter('ALL');setDeadline('OVERDUE');setSearch('');setPage(0)}}>View overdue</button></div>}
   <div className="register-toolbar"><label>Search handovers<input type="search" maxLength={160} value={search} onChange={e=>{setSearch(e.target.value);setPage(0)}} placeholder="Title, site or participant"/></label><label>Status<select value={filter} onChange={e=>{setFilter(e.target.value);setPage(0)}}><option value="ALL">All statuses</option>{Object.entries(labels).map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label><label>Acceptance target<select value={deadline} onChange={e=>{setDeadline(e.target.value);setPage(0)}}><option value="ALL">Any target</option>{Object.entries(deadlineLabels).filter(([value])=>value!=='CANCELLED').map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label><button className="register-refresh" type="button" disabled={loading} onClick={()=>setRetry(n=>n+1)}>Refresh register</button></div>
   {loading?<p role="status">Loading handover register…</p>:error?<div className="register-empty" role="alert"><h2>{expired?'Session expired':'Register unavailable'}</h2><p>{error}</p>{expired?<a className="primary" href="/login">Sign in again</a>:<button onClick={()=>setRetry(n=>n+1)}>Retry</button>}</div>:result&&records.length===0?<div className="register-empty"><svg width="48" height="48" viewBox="0 0 48 48" fill="none" aria-hidden="true"><rect x="9" y="5" width="30" height="38" rx="3" stroke="currentColor" strokeWidth="1.5"/><path d="M16 15h16M16 22h16M16 29h10" stroke="currentColor" strokeWidth="1.5"/></svg><h2>{result.counts.all?'No matching handovers':'No handovers yet'}</h2><p>{result.counts.all?'Adjust the queue, search or status filter.':'Prepare your first handover to define responsibility and evidence requirements.'}</p>{result.counts.all>0?<button onClick={reset}>Clear filters</button>:onAddTeammates&&<div className="first-run"><h3>Set up your team</h3><p>Add a teammate as a receiver before creating your first transfer. You can also publish an evidence standard for recurring work.</p><button className="primary" onClick={onAddTeammates}>Add a teammate</button></div>}</div>:result&&<>
    <div className="register-results-bar"><p className="register-count" role="status">Showing {result.page*result.size+1}–{result.page*result.size+records.length} of {result.totalMatches} matching records · most recently updated first</p><button className="export-register" disabled={exporting} onClick={async()=>{setExporting(true);setExportError('');try{await exportRegister(organization,new URLSearchParams({queue,status:filter,search,deadline}));}catch(e){setExportError(e instanceof Error?e.message:'Unable to export register.')}finally{setExporting(false)}}}>{exporting?'Exporting…':'Export matching CSV ↓'}</button></div>
    {exportError&&<p role="alert">{exportError}</p>}
    <div className="register-table" tabIndex={0} role="region" aria-label="Handover records"><table role="table"><thead role="rowgroup"><tr><th>Handover</th><th>Status</th><th>Evidence</th><th>Current owner</th></tr></thead><tbody role="rowgroup">
     {records.map(r=><tr role="row" key={r.id}><td role="cell"><button className="record-link" onClick={()=>setSelectedRecord(r.id)}>{r.title}</button>{r.site&&<small className="register-site">{r.site}</small>}{r.standardName&&<small>Standard: {r.standardName}</small>}<small>{r.sender} → {r.receiver}</small><small>Updated {new Date(r.updatedAt).toLocaleDateString()}</small>{r.acceptanceTarget&&<Deadline value={r.acceptanceTarget} state={r.deadlineState}/>}{r.queue==='action'&&<span className="action-indicator">{r.status==='OFFERED'?'Review evidence':r.status==='RETURNED'?'Correct evidence':'Prepare evidence'}</span>}</td><td role="cell" data-label="Status"><span className={'handover-status status-'+r.status.toLowerCase()}>{labels[r.status]??r.status}</span></td><td role="cell" data-label="Evidence"><span>{r.attached} / {r.required} attached</span><progress aria-label={'Evidence for '+r.title} max={Math.max(1,r.required)} value={r.attached}/></td><td role="cell" data-label="Current owner">{r.owner}</td></tr>)}
    </tbody></table></div>
    {pages>1&&<nav className="register-pagination" aria-label="Handover pagination"><span>Page {result.page+1} of {pages}</span><div><button disabled={result.page===0} onClick={()=>setPage(result.page-1)}>Previous</button><button disabled={result.page+1>=pages} onClick={()=>setPage(result.page+1)}>Next</button></div></nav>}
   </>}
  </>}
 </section>
}
