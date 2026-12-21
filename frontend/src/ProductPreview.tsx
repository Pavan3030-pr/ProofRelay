import {useReducer} from 'react';

type Stage='DRAFT'|'OFFERED'|'RETURNED'|'ACCEPTED';
type Proof='report'|'checklist';
type Activity={actor:string;label:string;detail:string};
type Sample={stage:Stage;attached:Proof[];corrected:boolean;events:Activity[]};
type Action={type:'attach';proof:Proof}|{type:'offer'|'return'|'accept'|'reset'};
const sender='Maintenance team',receiver='Site operations';
const initial=():Sample=>({stage:'DRAFT',attached:[],corrected:false,events:[{actor:sender,label:'Draft prepared',detail:'Two evidence requirements assigned.'}]});
const proofNames:Record<Proof,string>={report:'Maintenance report',checklist:'Safety checklist'};
const statusLabels:Record<Stage,string>={DRAFT:'Draft',OFFERED:'Awaiting acceptance',RETURNED:'Returned for correction',ACCEPTED:'Accepted'};
const reason='Add the final pressure reading to the maintenance report.';
function transition(state:Sample,action:Action):Sample{
 const add=(next:Partial<Sample>,activity:Activity):Sample=>({...state,...next,events:[activity,...state.events]});
 if(action.type==='reset')return initial();
 if(action.type==='attach'&&['DRAFT','RETURNED'].includes(state.stage)&&!state.attached.includes(action.proof)){
  return add({attached:[...state.attached,action.proof]},{actor:sender,label:'Sample evidence attached',detail:proofNames[action.proof]});
 }
 if(action.type==='offer'&&['DRAFT','RETURNED'].includes(state.stage)&&state.attached.length===2){
  return add({stage:'OFFERED'},{actor:sender,label:'Offered for acceptance',detail:'Maintenance team remains responsible.'});
 }
 if(action.type==='return'&&state.stage==='OFFERED'){
  return add({stage:'RETURNED',attached:[],corrected:true},{actor:receiver,label:'Returned for correction',detail:reason});
 }
 if(action.type==='accept'&&state.stage==='OFFERED'){
  return add({stage:'ACCEPTED'},{actor:receiver,label:'Responsibility accepted',detail:'Site operations is now the owner. Record locked.'});
 }
 return state;
}
function downloadReceipt(state:Sample){
 if(state.stage!=='ACCEPTED')return;
 const body=[
  'PROOFRELAY | SAMPLE ACCEPTANCE RECEIPT',
  'SYNTHETIC PUBLIC PREVIEW — not a production record or verified evidence.',
  'Handover: Water pump maintenance','Status: ACCEPTED','Previous owner: '+sender,'Current owner: '+receiver,
  'Sample evidence: '+state.attached.map(x=>proofNames[x]).join(', '),
  '', 'SAMPLE ACTIVITY',...state.events.slice().reverse().map((e,i)=>(i+1)+'. '+e.actor+' — '+e.label+' — '+e.detail)
 ].join('\n');
 const url=URL.createObjectURL(new Blob([body],{type:'text/plain;charset=utf-8'}));
 const link=document.createElement('a');link.href=url;link.download='proofrelay-sample-acceptance-receipt.txt';document.body.appendChild(link);link.click();link.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);
}
export function ProductPreview(){
 const [state,dispatch]=useReducer(transition,undefined,initial);
 const accepted=state.stage==='ACCEPTED',editable=state.stage==='DRAFT'||state.stage==='RETURNED',review=state.stage==='OFFERED';
 const owner=accepted?receiver:sender;
 const guide=accepted?'The transfer is complete. Download the sample receipt to see the final outcome.':review?'Review the attached sample records. You can request a correction or accept responsibility.':state.stage==='RETURNED'?'The receiver requested a pressure reading. Attach both revised samples before offering again.':'Attach both sample documents before offering this handover.';
 return <section className="product-preview-section" id="product-preview" aria-labelledby="preview-title">
  <div className="preview-intro">
   <div><p className="precision-kicker">Explore the product</p><h2 id="preview-title">Try a maintenance handover.</h2><p>Experience the sender-to-receiver workflow and see exactly when responsibility transfers.</p></div>
   <div className="preview-disclaimer"><strong>Interactive sample · no sign-in</strong><span>Synthetic data only. Nothing is uploaded or written to the live workspace.</span></div>
  </div>
  <div className="preview-workspace">
   <div className="preview-record">
    <div className="preview-record-heading"><div><p className="eyebrow">Sample facility / Plant room</p><h3>Water pump maintenance</h3></div><span className={'handover-status detail-state status-'+state.stage.toLowerCase()} role="status">{statusLabels[state.stage]}</span></div>
    <div className="preview-owners"><div><small>{accepted?'Previous owner':'Current owner'}</small><strong>{sender}</strong></div><span aria-hidden="true">→</span><div className={accepted?'accepted-owner':''}><small>{accepted?'Current owner':'Proposed receiver'}</small><strong>{receiver}</strong></div></div>
    <div className="preview-owner-note">Current responsibility: <strong>{owner}</strong></div>
    <div className="preview-evidence">
      <div className="detail-section-heading"><div><h4>Required sample evidence</h4><p>{state.attached.length} of 2 attached</p></div><progress aria-label="Sample evidence completeness" value={state.attached.length} max={2}/></div>
      {(['report','checklist'] as const).map(proof=>{
        const attached=state.attached.includes(proof),content=proof==='report'?(state.corrected?'Pump inspection complete. Final pressure: 42 psi.':'Pump inspection complete. Final pressure reading not recorded.'):'Isolation released. Tools removed. Work area left clear.';
        return <div className="preview-proof" key={proof}><div className="preview-proof-header"><strong>{proofNames[proof]}</strong><span className={attached?'evidence-ready':'evidence-missing'}>{attached?'Attached':'Missing'}</span></div>{attached?<details><summary>Inspect sample document</summary><p>{content}</p></details>:editable?<button onClick={()=>dispatch({type:'attach',proof})}>Attach sample {proof}</button>:null}</div>
      })}
    </div>
    <div className="preview-decision"><p className="preview-actor">{accepted?'Completed transfer':review?'Acting as site operations':'Acting as maintenance team'}</p><h4>{accepted?'Responsibility transferred':review?'Review and decide':'Prepare evidence'}</h4><p role="status">{guide}</p>
     {editable&&<button className="primary" disabled={state.attached.length!==2} onClick={()=>dispatch({type:'offer'})}>Offer sample for acceptance</button>}
     {review&&<div className="preview-actions"><button className="primary" onClick={()=>dispatch({type:'accept'})}>Accept sample responsibility</button><button onClick={()=>dispatch({type:'return'})}>Request correction</button></div>}
     {accepted&&<button className="primary" onClick={()=>downloadReceipt(state)}>Download sample receipt ↓</button>}
    </div>
   </div>
   <aside className="preview-history" aria-label="Sample activity history"><div className="preview-history-top"><h3>Activity history</h3><button onClick={()=>dispatch({type:'reset'})}>Reset preview</button></div><p>Every sample decision is shown in this session.</p><ol>{state.events.map((event,index)=><li key={state.events.length-index}><strong>{event.label}</strong><span>{event.actor}</span><p>{event.detail}</p></li>)}</ol><p className="preview-history-note">For persistent files, identity checks and real acceptance receipts, <a href="/login">sign in to the workspace</a>.</p></aside>
  </div>
 </section>
}
