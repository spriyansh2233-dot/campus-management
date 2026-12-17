import {Link} from 'react-router-dom'
import {ArrowRight,Plus,ClipboardList,Clock3,Timer,CircleCheck,RefreshCw} from 'lucide-react'
import {useAuth} from '../context/AuthContext'
import {useData} from '../hooks/useData'
import {PageHeader,Load,StatsCard,ErrorMessage} from '../components/UI'
import ComplaintTable from '../components/ComplaintTable'
import {totals} from '../utils/tickets'
export default function Dashboard(){
const {user,admin}=useAuth()
const list=useData(admin?'/complaints?size=5':'/complaints/my')
const stats=useData(admin?'/complaints/dashboard':null)
const counts=admin?stats.data:list.data&&totals(list.data)
const cards=[['Total complaints','total',ClipboardList,'blue'],['Pending','pending',Clock3,'amber'],['In progress','inProgress',Timer,'purple'],['Resolved','resolved',CircleCheck,'green']]
function refresh(){list.reload();stats.reload()}
return <><PageHeader title={admin?'Dashboard':'Hello, '+user.name.split(' ')[0]} subtitle={admin?'Campus-wide complaint overview':'Track your campus complaints and their progress.'}>
{admin?<button className="secondary" onClick={refresh}><RefreshCw/>Refresh</button>:<Link className="primary" to="new"><Plus/>New complaint</Link>}</PageHeader>
<ErrorMessage error={stats.error} retry={stats.reload}/>
<div className="stats">{cards.map(([label,key,icon,color])=><StatsCard key={key} label={label} icon={icon} color={color} value={counts?.[key]??'—'}/>)}</div>
{admin&&counts&&<div className="panel rate"><h2>Resolution rate</h2><progress max="100" value={counts.resolutionRatePercent} aria-label="Resolution rate"/><strong>{counts.resolutionRatePercent}%</strong></div>}
<section className="panel"><div className="row padded"><h2>Recent complaints</h2><Link className="link" to="complaints">View all <ArrowRight size={16}/></Link></div>
<Load query={list}>{items=><ComplaintTable items={items.slice(0,5)}/>}</Load></section></>
}
