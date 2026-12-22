import type {ReactNode} from 'react';
export function Status({children,error=false}:{children:ReactNode;error?:boolean}){return <p role={error?'alert':'status'}>{children}</p>}
export function Brand(){return <a className="brand" href="/" aria-label="ProofRelay home"><svg className="brand-mark" width="36" height="36" viewBox="0 0 36 36" fill="none" aria-hidden="true"><rect width="36" height="36" rx="11" fill="currentColor"/><path d="M8 13h15m-4-4 4 4-4 4M28 23H13m4-4-4 4 4 4" stroke="#fffdf9" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round"/></svg><strong>ProofRelay</strong></a>}
