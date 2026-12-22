import {useEffect,useRef} from 'react';

export type EditState='clean'|'dirty'|'saving'|'uncertain';

/** Editors announce state to the shell so moving to another screen cannot silently discard work. */
export function useEditState(state:EditState,onChange:(state:EditState)=>void){
 useEffect(()=>{onChange(state)},[state,onChange]);
 useEffect(()=>()=>onChange('clean'),[onChange]);
}

/** Move keyboard focus to the destination heading after an in-product view transition. */
export function useScreenFocus<T extends HTMLElement>(key:string){
 const ref=useRef<T>(null),previous=useRef(key);
 useEffect(()=>{
  if(previous.current===key)return;
  previous.current=key;
  const root=ref.current;
  const heading=root?.querySelector<HTMLElement>('h1:not(.sr-only), h2');
  if(heading){heading.tabIndex=-1;heading.focus();}
  else root?.focus();
 },[key]);
 return ref;
}
