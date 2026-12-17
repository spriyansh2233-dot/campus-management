import {useState} from 'react'
import {Link} from 'react-router-dom'
import {Plus,ChevronLeft,ChevronRight} from 'lucide-react'
import {useData} from '../hooks/useData'
import {useAuth} from '../context/AuthContext'
import {PageHeader,Load,ErrorMessage} from '../components/UI'
import ComplaintTable from '../components/ComplaintTable'
import {labels,searchTickets} from '../utils/tickets'
export default function Tickets(){
const {admin}=useAuth()
const [page,setPage]=useState(0),[search,setSearch]=useState(''),[status,setStatus]=useState(''),[category,setCategory]=useState('')
const categories=useData(admin?'/categories':null)
const size=8
const params=new URLSearchParams()
if(status)params.set('status',status)
if(category)params.set('categoryId',category)
if(!search.trim()){params.set('page',page);params.set('size',size)}
const list=useData((admin?'/complaints':'/complaints/my')+'?'+params)
function filter(set){return e=>{set(e.target.value);setPage(0)}}
return <><PageHeader title={admin?'Complaints':'My complaints'} subtitle={admin?'Open a ticket to assign staff or change its status.':'Open a ticket to see its latest status.'}>{!admin&&<Link to="/student/new" className="primary"><Plus/>New complaint</Link>}</PageHeader>
<section className="panel"><div className="filters">
<input type="search" aria-label="Search complaints" placeholder="Search tickets, locations or descriptions" value={search} onChange={filter(setSearch)}/>
{admin&&<><select aria-label="Filter status" value={status} onChange={filter(setStatus)}><option value="">All statuses</option>{Object.entries(labels).map(([id,name])=><option value={id} key={id}>{name}</option>)}</select>
<select aria-label="Filter category" value={category} onChange={filter(setCategory)}><option value="">All categories</option>{categories.data?.map(c=><option value={c.id} key={c.id}>{c.name}</option>)}</select></>}
</div><ErrorMessage error={categories.error} retry={categories.reload}/>
<Load query={list}>{items=>{
const matches=search.trim()?searchTickets(items,search):items
const visible=search.trim()?matches.slice(page*size,(page+1)*size):items
const more=search.trim()?matches.length>(page+1)*size:items.length===size
return <><ComplaintTable items={visible} filtered={!!(page||search||category||status)}/>
{(page>0||more)&&<div className="row padded"><button className="secondary" disabled={!page} onClick={()=>setPage(page-1)}><ChevronLeft/>Previous</button>Page {page+1}<button className="secondary" disabled={!more} onClick={()=>setPage(page+1)}>Next<ChevronRight/></button></div>}</>
}}</Load></section></>
}
