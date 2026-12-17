export const labels={PENDING:'Pending',IN_PROGRESS:'In progress',RESOLVED:'Resolved'}
export function totals(items){
const summary={total:items.length,pending:0,inProgress:0,resolved:0}
const key={PENDING:'pending',IN_PROGRESS:'inProgress',RESOLVED:'resolved'}
for(const item of items)summary[key[item.status]]++
return summary
}
export function nextStatus(ticket){
if(ticket.status==='PENDING'&&ticket.assignedStaff)return 'IN_PROGRESS'
if(ticket.status==='IN_PROGRESS')return 'RESOLVED'
return null
}
export function date(value,time=false){
return new Date(value).toLocaleString('en-GB',{day:'numeric',month:'short',year:'numeric',...(time?{hour:'2-digit',minute:'2-digit'}:{})})
}
export function searchTickets(items,query){
const term=query.trim().toLowerCase()
return items.filter(item=>[item.ticketCode,item.studentName,item.description,item.location,item.category,item.assignedStaff].some(field=>field?.toLowerCase().includes(term)))
}
