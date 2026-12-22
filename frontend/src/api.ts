export type Session = {email:string;csrfToken:string;csrfHeader:string;passwordChangeRequired:boolean};
export type Organization = {organizationId:string;name:string;role:string};
export type Member = {accountId:string;email:string;role:string};
export class ApiError extends Error {
 constructor(public status:number,message:string){super(message);}
}
// Bound request time; cancellation and uncertain mutation outcomes are never automatically retried.
export async function request<T>(path:string,init:RequestInit={}):Promise<T>{
 const controller=new AbortController();
 const abort=()=>controller.abort(init.signal?.reason);
 if(init.signal?.aborted)abort();
 else init.signal?.addEventListener('abort',abort,{once:true});
 const timeout=setTimeout(()=>controller.abort(),30000);
 try{
  const response=await fetch(path,{...init,signal:controller.signal,credentials:'same-origin',headers:{Accept:'application/json',...init.headers}});
  if(!response.ok){
   const problem=await response.json().catch(()=>null);
   throw new ApiError(response.status,problem?.detail ?? (response.status===401?'Please sign in to continue.':'Request could not be completed.'));
  }
  if(response.status===204)return undefined as T;
  return await response.json() as T;
 }catch(e){
  if(e instanceof ApiError)throw e;
  if(init.signal?.aborted)throw e;
  throw new ApiError(0,controller.signal.aborted?'Request timed out. Refresh before retrying a change.':'Connection interrupted. Refresh before retrying a change.');
 }finally{
  clearTimeout(timeout);init.signal?.removeEventListener('abort',abort);
 }
}
export const session=()=>request<Session>('/api/session');
export const organizations=()=>request<Organization[]>('/api/organizations');
export const members=(id:string)=>request<Member[]>('/api/organizations/'+encodeURIComponent(id)+'/members');

export const createMember=(id:string,s:Session,data:{email:string;password:string;role:string})=>request<{accountId:string}>('/api/organizations/'+encodeURIComponent(id)+'/members',{method:'POST',headers:{'Content-Type':'application/json',[s.csrfHeader]:s.csrfToken},body:JSON.stringify(data)});
export const removeMember=(id:string,account:string,s:Session)=>request<void>('/api/organizations/'+encodeURIComponent(id)+'/members/'+encodeURIComponent(account),{method:'DELETE',headers:{[s.csrfHeader]:s.csrfToken}});

// Reports are downloaded only on a user action. Preserve the current filter set.
export async function exportRegister(organization:string,filters:URLSearchParams):Promise<void>{
 const controller=new AbortController(),timeout=setTimeout(()=>controller.abort(),30000);
 try{
  const response=await fetch('/api/organizations/'+encodeURIComponent(organization)+'/handovers/register/export?'+filters,{credentials:'same-origin',signal:controller.signal,headers:{Accept:'text/csv'}});
  if(!response.ok){const p=await response.json().catch(()=>null);throw new ApiError(response.status,p?.detail??'Unable to export the register.');}
  const blob=await response.blob(),url=URL.createObjectURL(blob),a=document.createElement('a');
  a.href=url;a.download='proofrelay-handover-register.csv';document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
 }catch(e){if(e instanceof ApiError)throw e;throw new ApiError(0,'Unable to download the register. Try again.');}
 finally{clearTimeout(timeout);}
}
