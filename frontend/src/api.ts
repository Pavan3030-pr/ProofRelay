export type Session = {email:string;csrfToken:string;csrfHeader:string};
export type Organization = {organizationId:string;role:string};
export type Member = {email:string;role:string};
export class ApiError extends Error {
 constructor(public status:number,message:string){super(message);}
}
export async function request<T>(path:string,init:RequestInit={}):Promise<T>{
 const response=await fetch(path,{...init,credentials:'same-origin',headers:{Accept:'application/json',...init.headers}});
 if(!response.ok){
 const problem=await response.json().catch(()=>null);
 throw new ApiError(response.status,problem?.detail ?? (response.status===401?'Please sign in to continue.':'Request could not be completed.'));
 }
 if(response.status===204)return undefined as T;
 return response.json() as Promise<T>;
}
export const session=()=>request<Session>('/api/session');
export const organizations=()=>request<Organization[]>('/api/organizations');
export const members=(id:string)=>request<Member[]>('/api/organizations/'+encodeURIComponent(id)+'/members');
