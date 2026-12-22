export const deadlineLabels:Record<string,string>={NONE:'No target',OVERDUE:'Overdue',DUE_SOON:'Due within 24 hours',ON_TRACK:'On track',MET:'Accepted on time',MISSED:'Accepted late',CANCELLED:'Cancelled'};
export const deadlineTime=(value:string)=>new Date(value).toLocaleString(undefined,{dateStyle:'medium',timeStyle:'short'});
export function Deadline({value,state}:{value:string|null;state:string}){
 if(!value)return <span className="target-none">No target</span>;
 return <span className="target-display"><span className={'target-state target-'+state.toLowerCase()}>{deadlineLabels[state]??state}</span><time dateTime={value}>{deadlineTime(value)}</time></span>
}
