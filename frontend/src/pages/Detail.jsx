import {useState} from 'react'
import {useParams,useLocation,Link} from 'react-router-dom'
import {RefreshCw,ArrowLeft,Check} from 'lucide-react'
import {useData,useAction} from '../hooks/useData'
import {useAuth} from '../context/AuthContext'
import {PageHeader,StatusBadge,Load,ConfirmationDialog,ErrorMessage,fields} from '../components/UI'
import {labels,nextStatus,date} from '../utils/tickets'
export default function Detail(){
const {id}=useParams(),{state}=useLocation(),{admin,api}=useAuth()
const path='/complaints/'+id, ticket=useData(path)
const [dialog,setDialog]=useState(''),[notice,setNotice]=useState(state?.notice||'')
const staff=useData(dialog==='assign'?'/staff':null)
const {run,busy,error}=useAction()
function save(e,item){const values=fields(e);run(async()=>{
await api.put(path+'/'+dialog,dialog==='assign'?{staffId:Number(values.staffId)}:{status:nextStatus(item)})
setNotice('Complaint updated successfully.');setDialog('');ticket.reload()
})}
return <><Link className="link" to={(admin?'/admin':'/student')+'/complaints'}><ArrowLeft/>Complaints</Link>
<Load query={ticket}>{item=><><PageHeader title={item.ticketCode} subtitle={item.category+' · '+item.location}><button className="secondary" onClick={ticket.reload}><RefreshCw/>Refresh</button></PageHeader>
{notice&&<p role="status" className="success">{notice}</p>}
<section className="panel padded"><div className="row"><h2>Complaint details</h2><StatusBadge status={item.status}/></div><p className="description">{item.description}</p>
<dl>{Object.entries({'Reported by':item.studentName,'Assigned staff':item.assignedStaff||'Unassigned','Created':date(item.createdAt,true),'Updated':date(item.updatedAt,true),...(item.resolvedAt?{'Resolved':date(item.resolvedAt,true)}:{})}).map(([k,v])=><div key={k}><dt>{k}</dt><dd>{v}</dd></div>)}</dl>
<ol className="steps">{Object.entries(labels).map(([key,label],i)=><li className={i<=Object.keys(labels).indexOf(item.status)?'done':''} key={key}>{label}</li>)}</ol>
{admin&&item.status!=='RESOLVED'&&<div className="actions"><button className="secondary" onClick={()=>setDialog('assign')}>Assign staff</button><button className="primary" disabled={!nextStatus(item)} onClick={()=>setDialog('status')}>{item.status==='PENDING'?'Start work':'Resolve complaint'}</button></div>}
</section>{dialog&&<ConfirmationDialog busy={busy} close={()=>setDialog('')} title={dialog==='assign'?'Assign maintenance staff':'Confirm status change'}><form onSubmit={e=>save(e,item)}>
{dialog==='assign'?<Load query={staff}>{items=><label>Maintenance staff<select required defaultValue="" name="staffId"><option value="">Select staff</option>{items.map(s=><option key={s.id} value={s.id}>{s.name} · {s.department}</option>)}</select>{!items.length&&'Register a maintenance worker in the staff directory first.'}</label>}</Load>:<p>Move {item.ticketCode} to {labels[nextStatus(item)]}?</p>}
<ErrorMessage error={error}/><button className="primary" disabled={busy||(dialog==='assign'&&!staff.data?.length)}><Check/>Confirm</button></form></ConfirmationDialog>}</>}</Load></>
}
