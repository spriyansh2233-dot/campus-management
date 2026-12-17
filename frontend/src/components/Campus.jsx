// An original campus skyline. Repeated windows share the same architectural grid.
function Wing({x,y,columns}){
const width=columns*38+20
return <g transform={'translate('+x+' '+y+')'}>
<rect width={width} height="270" fill="#4354a0"/>
<path d={'M-6 0h'+(width+12)+'v10H-6Z'} fill="#abbafa"/>
{[0,1,2].map(row=><g key={row} transform={'translate(0 '+(row*67+15)+')'}>
{Array.from({length:columns},(_,i)=><g key={i} transform={'translate('+(20+i*38)+' 0)'}>
<rect width="18" height="38" fill={(i+row)%3===0?'#ffdfac':'#192f70'}/>
<path d="M9 0v38M0 14h18" stroke="#485a99" strokeWidth="2"/>
</g>)}
<rect y="47" width={width} height="5" fill="#7286ce"/>
</g>)}</g>}
export default function Campus(){
return <svg viewBox="0 0 760 440" aria-hidden="true" className="campus">
<circle cx="566" cy="114" r="78" fill="#ffdfb1"/>
<path fill="#bec6ff" opacity=".45" d="M0 140h260l-91 7H0M480 119h280v9H590M319 78h197l-73 4H340"/>
<path fill="#6479c0" d="M0 208l117-46 135 44 180-61 87 27 112-30 129 52v220H0"/>
<Wing x={-32} y={202} columns={7}/><Wing x={500} y={202} columns={7}/>
<Wing x={112} y={173} columns={6}/><Wing x={399} y={173} columns={6}/>
<path fill="#344688" d="M328 223V98h104v125"/>
<path fill="#192f70" d="M316 99l64-58 64 58z"/>
<path stroke="#edf1ff" strokeWidth="3" d="M380 46V6"/><path fill="#ffc695" d="M380 7l40 8-40 10"/>
<circle cx="380" cy="135" r="26" fill="#fff1ce" stroke="#8599e1" strokeWidth="5"/>
<path stroke="#24376d" strokeWidth="3" fill="none" d="M380 119v16l12 7"/>
<rect x="253" y="233" width="254" height="170" fill="#192e68"/>
<path d="M228 227l152-63 152 63v14H228Z" fill="#a7baf4"/>
<path d="M259 222l121-49 121 49Z" fill="#435797"/>
{[0,1,2].map(i=><path key={i} transform={'translate('+(281+i*72)+' 277)'} d="M0 80V0a27 27 0 0 1 54 0v80Z" fill="#ffcf94"/>)}
{[0,1,2,3].map(i=><g key={i} transform={'translate('+(260+i*72)+' 240)'} fill="#a7baf4"><rect width="24" height="121"/><rect x="-5" width="34" height="9"/></g>)}
<path d="M0 360h760v80H0" fill="#182c63"/><path d="M301 367h158l90 73H205" fill="#677ec4"/>
{[0,1,2].map(i=><rect key={i} x={242-i*9} y={358+i*8} width={276+i*18} height="6" fill="#9baeea"/>)}
{[32,118,188,574,650,744].map((x,i)=><g key={x} transform={'translate('+x+' 398) scale('+[1.32,1,.68,.75,1.1,1.25][i]+')'} fill="#112557">
<rect x="-5" y="-135" width="10" height="145"/><ellipse cy="-126" rx="45" ry="83"/><circle cy="-102" cx="-26" r="38"/><circle cy="-93" cx="28" r="39"/></g>)}
<path fill="#0c1d48" d="M0 363Q129 330 294 440H0M760 357Q622 335 484 440H760"/>
</svg>}
