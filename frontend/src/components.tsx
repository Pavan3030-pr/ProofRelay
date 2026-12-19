import type {ReactNode} from 'react';
export function Status({children,error=false}:{children:ReactNode;error?:boolean}){return <p role={error?'alert':'status'}>{children}</p>}
export function Brand(){return <a className="brand" href="/">ProofRelay<span>Operations assurance</span></a>}
