import {ProductPreview} from './ProductPreview';

const outcomes=[
 {title:'Make every requirement clear.',text:'Publish reusable evidence standards for recurring maintenance, then add the specific proof this job needs.',symbol:'01'},
 {title:'Keep ownership explicit.',text:'A receiver reviews the actual files. If something is missing, return the handover with a correction instead of transferring responsibility.',symbol:'02'},
 {title:'Close with a record.',text:'Acceptance locks the transfer. Download a receipt and revisit the evidence and decision history whenever you need it.',symbol:'03'}
];

function TransferIllustration(){return <figure className="hero-visual" aria-label="Illustrative ProofRelay transfer record">
 <div className="visual-pattern" aria-hidden="true"/>
 <div className="hero-app">
  <div className="hero-app-top"><div className="hero-app-mark" aria-hidden="true">↔</div><strong>ProofRelay</strong><span>Illustrative record / 024</span></div>
  <div className="hero-app-body">
   <div className="hero-record-head"><div><p>BUILDING A · PLANT ROOM</p><h2>Water pump maintenance</h2></div><span className="hero-status"><i/> In review</span></div>
   <div className="hero-ownership">
    <div><span>Current owner</span><div className="hero-person"><b>MT</b><div><strong>Maintenance</strong><small>Retains responsibility</small></div></div></div>
    <span className="hero-transfer-arrow" aria-hidden="true">→</span>
    <div><span>Proposed receiver</span><div className="hero-person"><b className="receiver-avatar">SO</b><div><strong>Site operations</strong><small>Acceptance required</small></div></div></div>
   </div>
   <div className="hero-proof-heading"><strong>Required evidence</strong><span>2 of 2 attached</span></div>
   <div className="hero-progress"><i/></div>
   <div className="hero-file"><div className="file-icon" aria-hidden="true">↗</div><div><strong>Service report</strong><small>PDF document</small></div><span>✓ Attached</span></div>
   <div className="hero-file"><div className="file-icon" aria-hidden="true">↗</div><div><strong>Inspection photo</strong><small>Image attachment</small></div><span>✓ Attached</span></div>
   <div className="hero-decision"><div className="hero-lock" aria-hidden="true">→</div><div><strong>Waiting for acceptance</strong><p>Ownership stays with Maintenance until Site operations accepts.</p></div></div>
  </div>
 </div>
 <figcaption className="hero-caption"><span className="hero-caption-dot" aria-hidden="true"/> A handover only changes hands when the receiver accepts.</figcaption>
 </figure>}
export function Landing(){return <div className="relay-home" id="primary-content" tabIndex={-1}>
 <section className="relay-hero">
  <div className="relay-hero-copy">
   <p className="relay-audience">For maintenance and operations teams</p>
   <h1>Work done.<br/><em>Ownership clear.</em></h1>
   <p className="relay-lead">Finish the job without leaving responsibility in limbo. ProofRelay brings evidence, review and acceptance into one dependable handover.</p>
   <div className="precision-actions relay-actions"><a className="primary" href="/signup">Create your workspace <span aria-hidden="true">↗</span></a><a className="secondary-link" href="#product-preview">Try interactive preview <span aria-hidden="true">→</span></a></div>
   <p className="relay-try-note">Already have access? <a href="/login">Sign in to workspace</a>. The interactive preview needs no account.</p>
  </div>
  <TransferIllustration/>
 </section>
 <section className="value-band" aria-label="Handover principles"><div><strong>Evidence first</strong><span>Required proof before an offer</span></div><div><strong>Explicit acceptance</strong><span>Ownership never moves by assumption</span></div><div><strong>Traceable decisions</strong><span>Receipts and revision history</span></div></section>
 <section className="relay-process" id="handover-standard">
  <div className="relay-section-intro"><div><p className="section-label">How it works</p><h2>One record.<br/><em>Three decisions.</em></h2></div><p>Replace scattered messages and checklists with a record that stays with the work from preparation through acceptance.</p></div>
  <ol className="relay-process-list">{outcomes.map((item,index)=><li key={item.title}><span className="step-marker" aria-hidden="true">{item.symbol}</span><h3>{['Prepare','Review','Accept'][index]}</h3><strong>{item.title}</strong><p>{item.text}</p></li>)}</ol>
 </section>
 <ProductPreview/>
 <section className="relay-closing"><div><p className="section-label">Built for accountable teams</p><h2>The next shift deserves <em>a clear start.</em></h2><p>Authorised teams create persistent handovers, attach real evidence, record decisions and download acceptance receipts.</p></div><a className="primary" href="/signup">Create an account <span aria-hidden="true">↗</span></a></section>
 <footer className="relay-footer"><strong>ProofRelay</strong><p>Evidence-backed operational handovers.</p><a href="#product-preview">Try the preview</a></footer>
 </div>}
