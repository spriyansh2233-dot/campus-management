import {Link} from 'react-router-dom'
import {ChevronRight} from 'lucide-react'
import {StatusBadge,EmptyState} from './UI'
import {date} from '../utils/tickets'
import {useAuth} from '../context/AuthContext'
export function ComplaintCard({item,to,admin}){
return <Link className="ticketcard" to={to}><div className="row"><b>{item.ticketCode}</b><StatusBadge status={item.status}/></div><strong>{item.category} · {item.location}</strong><p>{item.description}</p>{admin&&<span>{item.studentName}</span>}<div className="row"><span>{item.assignedStaff||'Unassigned'}</span>{date(item.createdAt)}</div></Link>
}
export default function ComplaintTable({items,filtered=false}){
const {admin}=useAuth()
const path=(admin?'/admin':'/student')+'/complaints/'
if(!items.length)return <EmptyState>{filtered?'No matching complaints.':'No complaints yet.'}</EmptyState>
return <><div className="cards">{items.map(item=><ComplaintCard key={item.id} item={item} admin={admin} to={path+item.id}/>)}</div>
<table><thead><tr><th>Ticket ID</th>{admin&&<th>Student</th>}<th>Complaint</th><th>Location</th><th>Assigned to</th><th>Status</th><th>Submitted</th><th/></tr></thead>
<tbody>{items.map(item=><tr key={item.id}><td><Link className="link" to={path+item.id}>{item.ticketCode}</Link></td>{admin&&<td>{item.studentName}</td>}<td><strong>{item.category}</strong><p className="preview">{item.description}</p></td><td>{item.location}</td><td>{item.assignedStaff||'Unassigned'}</td><td><StatusBadge status={item.status}/></td><td>{date(item.createdAt)}</td><td><ChevronRight size={16}/></td></tr>)}</tbody></table></>
}
