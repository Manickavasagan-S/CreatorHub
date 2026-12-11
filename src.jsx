import React,{useEffect,useState} from 'react';
import {createRoot} from 'react-dom/client';
import {Layers3,Compass,Heart,LibraryBig,ReceiptText,Store,LayoutDashboard,ShoppingBag,Search,Menu,X,ChevronDown,ChevronRight,Grid2X2,PanelsTopLeft,Shapes,Type,BookOpen,Code2,SlidersHorizontal,Sparkles,Download,Check,Plus,Trash2,UserRound,PackageOpen} from 'lucide-react';
import Dashboard from './Dashboard';
import {api,currentUser,signOut} from './api';
import SignIn from './SignIn';
import './style.css';

const sections=[['Explore',Compass],['Wishlist',Heart],['My library',LibraryBig],['Orders',ReceiptText]];
const icons={'All assets':Grid2X2,'UI Kits':Layers3,Templates:PanelsTopLeft,Graphics:Shapes,Fonts:Type,'E-books':BookOpen,Code:Code2};

const money=n=>'₹'+Number(n||0).toLocaleString('en-IN');
const read=(k,fallback)=>{try{return JSON.parse(localStorage.getItem(k))??fallback}catch{return fallback}};
function App(){
 const [user,setUser]=useState(()=>currentUser());
 useEffect(()=>{
   const sync=()=>setUser(currentUser());
   window.addEventListener('storage',sync);
   window.addEventListener('pageshow',sync);
   return ()=>{window.removeEventListener('storage',sync);window.removeEventListener('pageshow',sync)};
 },[]);
 if(!user)return <SignIn onSuccess={setUser}/>;
 return <Marketplace key={user.id} user={user} setUser={setUser} logout={()=>{signOut();setUser(null)}}/>;
}
function Marketplace({user,setUser,logout}){
 const [page,setPage]=useState('Explore'),[products,setProducts]=useState([]),[category,setCategory]=useState('All assets'),[query,setQuery]=useState(''),[sort,setSort]=useState('Featured'),[max,setMax]=useState(''),[filters,setFilters]=useState(false),[mobile,setMobile]=useState(false);
 const [dialog,setDialog]=useState(''),[detail,setDetail]=useState(null),[msg,setMsg]=useState(''),[busy,setBusy]=useState(false),[coupon,setCoupon]=useState('');
 const [cart,setCart]=useState(()=>read('cart-'+user.id,[])),[wish,setWish]=useState(()=>read('wish-'+user.id,[])),[library,setLibrary]=useState([]),[orders,setOrders]=useState([]),[reviews,setReviews]=useState([]),[rating,setRating]=useState(5),[review,setReview]=useState('');
 const refresh=async()=>{const [p,l,o]=await Promise.all([api('/products'),api('/library'),api('/orders'),api('/profile')]);setProducts(p);setLibrary(l);setOrders(o);setUser(currentUser())};
 useEffect(()=>{refresh().catch(e=>setMsg(e.message))},[user.id]);
 useEffect(()=>{if(!msg)return;const timer=setTimeout(()=>setMsg(''),3600);return()=>clearTimeout(timer)},[msg]);
 useEffect(()=>{const key=e=>{if(e.key==='Escape'){setDialog('');setMobile(false)}};window.addEventListener('keydown',key);return()=>window.removeEventListener('keydown',key)},[]);
 function go(p){setPage(p);setDialog('');setMobile(false);setQuery('');setCategory('All assets');setMax('');window.scrollTo(0,0)}
 function save(kind,ids){localStorage.setItem(kind+'-'+user.id,JSON.stringify(ids));(kind==='cart'?setCart:setWish)(ids)}
 function toggleWish(id){save('wish',wish.includes(id)?wish.filter(x=>x!==id):[...wish,id])}
 function openProduct(p){setDetail(p);setDialog('detail');setReviews([]);setReview('');api('/products/'+p.id+'/reviews').then(setReviews).catch(e=>setMsg(e.message))}
 async function run(fn){if(busy)return;setBusy(true);try{await fn()}catch(e){setMsg(e.message)}finally{setBusy(false)}}
 const cartItems=products.filter(p=>cart.includes(p.id));
 const owned=id=>library.some(i=>i.productId===id);
 const categories=[...new Set([...Object.keys(icons).slice(1),...products.map(p=>p.category)])];
 const visible=products.filter(p=>(page!=='Wishlist'||wish.includes(p.id))&&(category==='All assets'||category===p.category)&&(!max||p.price<=Number(max))&&[p.title,p.creator,p.category,...(p.tags||[])].join(' ').toLowerCase().includes(query.toLowerCase()));
 if(sort==='Price: low to high')visible.sort((a,b)=>a.price-b.price);
 if(sort==='Price: high to low')visible.sort((a,b)=>b.price-a.price);
 if(sort==='Newest')visible.sort((a,b)=>String(b.createdAt||'').localeCompare(String(a.createdAt||'')));
 const download=async id=>{const {url}=await api('/downloads/'+id,{method:'POST'});const link=document.createElement('a');link.href=url;link.download=library.find(i=>i.productId===id)?.file||products.find(p=>p.id===id)?.file||'asset';link.click()};
 const browse=()=>{setDialog('');requestAnimationFrame(()=>document.getElementById('catalog')?.scrollIntoView({behavior:'smooth'}))};
 const openRole=()=>{setMobile(false);setDialog('account')};
 return <div className="shell">
 {mobile&&<button aria-label="Close menu" className="mobile-shade" onClick={()=>setMobile(false)}/>}
 <aside className={'sidebar '+(mobile?'shown':'')}><button className="brand" onClick={()=>go('Explore')}><span className="brandmark"><Layers3 size={25} strokeWidth={2.5}/></span>CreatorHub</button>
 <small className="navlabel">MARKETPLACE</small><nav>{sections.map(([name,Icon])=><button key={name} className={page===name?'selected':''} onClick={()=>go(name)}><Icon size={19}/>{name}{name==='Wishlist'&&wish.length>0&&<small>{wish.length}</small>}</button>)}</nav>
 <div className="navline"/><small className="navlabel">{user.role==='customer'?'ACCOUNT':'WORKSPACE'}</small><nav><button className={page==='Workspace'?'selected':''} onClick={()=>go('Workspace')}>{user.role==='customer'?<LayoutDashboard size={19}/>:<Store size={19}/>}{user.role==='admin'?'Admin dashboard':user.role==='creator'?'Creator studio':'My dashboard'}</button></nav>

 <button className="account" onClick={openRole}><span className="avatar">{user.name.slice(0,1)}</span><span><b>{user.name}</b><small>{user.role} account</small></span><ChevronDown size={15}/></button></aside>
 <main><header className="top"><button className="mobile-menu icon" aria-label="Open menu" onClick={()=>setMobile(true)}><Menu/></button><div className="crumb">Marketplace <ChevronRight size={14}/> <strong>{page}</strong></div><div className="topright"><label className="search"><Search size={17}/><input aria-label="Search marketplace" placeholder="Search marketplace..." value={query} onChange={e=>{if(page!=='Explore'&&page!=='Wishlist')go('Explore');setQuery(e.target.value)}}/></label><button className="cartbtn" aria-label={'Shopping bag, '+cartItems.length+' items'} onClick={()=>setDialog('cart')}><ShoppingBag size={20}/>{cartItems.length>0&&<i>{cartItems.length}</i>}</button></div></header>
 <div className="content">
 {page==='Explore'&&!query&&<section className="hero"><div className="hero-copy"><span className="eyebrow"><Sparkles size={14}/> THE CREATOR MARKETPLACE</span><h1>Creative assets.<br/><em>Endless ideas.</em></h1><p>Discover digital goods from independent creators.</p><button className="primary" onClick={browse}>Explore assets <Grid2X2 size={15}/></button></div><img className="hero-art" src="/art/hero.svg" alt="Overlapping graphic design posters"/></section>}
 {['Explore','Wishlist'].includes(page)&&<section id="catalog"><div className="sectiontitle"><div><h2>{page==='Wishlist'?'Your wishlist':query?'Search results':'Explore marketplace'}</h2><p>{page==='Wishlist'?'Creative finds you’ve saved for later.':query?'Matches for “'+query+'”':'Handpicked resources for your next project.'}</p></div><button className={'secondary '+(filters?'on':'')} onClick={()=>setFilters(!filters)}><SlidersHorizontal size={16}/> Filters</button></div>
 <div className="chips">{['All assets',...categories].map(c=>{const I=icons[c]||Grid2X2;return <button key={c} className={c===category?'active':''} onClick={()=>setCategory(c)}><I size={15}/>{c}</button>})}</div>
 {filters&&<div className="filterbox"><label>Maximum price (₹) <input type="number" min="0" value={max} placeholder="Any price" onChange={e=>setMax(e.target.value)}/></label><button onClick={()=>{setMax('');setCategory('All assets');setSort('Featured')}}>Reset filters</button></div>}
 <div className="sortrow"><span>{visible.length} assets</span><label>Sort by <select value={sort} onChange={e=>setSort(e.target.value)}>{['Featured','Newest','Price: low to high','Price: high to low'].map(x=><option key={x}>{x}</option>)}</select></label></div>
 <div className="grid">{visible.map(p=><article className="card" key={p.id}><div className="cover"><button className="imagebutton" onClick={()=>openProduct(p)} aria-label={'Preview '+p.title}><img src={p.image} alt={p.title+' preview'}/></button><button className={'heart '+(wish.includes(p.id)?'saved':'')} aria-label={(wish.includes(p.id)?'Remove from':'Add to')+' wishlist: '+p.title} onClick={()=>toggleWish(p.id)}><Heart size={16} fill={wish.includes(p.id)?'currentColor':'none'}/></button></div><div className="cardbody"><span className="cat">{p.category}</span><button className="title" onClick={()=>openProduct(p)}>{p.title}</button><div className="cardfoot"><span>{p.creator}</span><b>{money(p.price)}</b></div></div></article>)}</div>{visible.length===0&&<Empty text={page==='Wishlist'&&!wish.length?'Save an asset with the heart button to find it here.':'No assets match your filters.'}/>}</section>}
 {page==='Workspace'&&<Dashboard user={user} api={api} notify={setMsg} refresh={refresh} categories={categories}/>}
 {page==='My library'&&<><h2>My library</h2><p>Your purchased assets are ready to download.</p>{library.map(i=><div className="row" key={i.productId}><b>{i.title}</b><button className="secondary" onClick={()=>run(()=>download(i.productId))}><Download size={16}/> Download</button></div>)}{!library.length&&<Empty text="Your purchases will appear here."/>}</>}
 {page==='Orders'&&<><h2>Order history</h2>{orders.map(o=><div className="row" key={o.id}><div><b>{o.items.map(i=>i.title).join(', ')}</b><p>{new Date(o.createdAt).toLocaleDateString()} · {o.status}{o.refundStatus?' · Refund '+o.refundStatus:''}</p></div><b>{money(o.total)}</b>{o.status==='paid'&&!o.refundStatus&&<button className="secondary" onClick={()=>run(async()=>{await api('/orders/'+o.id+'/refund',{method:'POST',body:{reason:'Customer requested a refund'}});await refresh()})}>Request refund</button>}</div>)}{!orders.length&&<Empty text="You haven’t placed any orders yet."/>}</>}
 </div></main>
 {dialog&&<div className="overlay" onMouseDown={e=>{if(e.target===e.currentTarget)setDialog('')}}><section className="modal" role="dialog" aria-modal="true" aria-label={dialog==='detail'?detail.title:dialog}><button className="close icon" autoFocus aria-label="Close dialog" onClick={()=>setDialog('')}><X size={20}/></button>
 {dialog==='account'&&<><h2>{user.name}</h2><p>{user.email}</p><button className="primary" onClick={logout}>Sign out</button></>}

 {dialog==='detail'&&detail&&<><img className="detailimg" src={detail.image} alt={detail.title}/><span className="cat">{detail.category}</span><h2>{detail.title}</h2><p>By {detail.creator}</p><p>{detail.description}</p><div className="buy"><strong>{money(detail.price)}</strong><button className="primary" onClick={()=>{if(owned(detail.id))go('My library');else if(cart.includes(detail.id))setDialog('cart');else{save('cart',[...cart,detail.id]);setMsg('Added to your bag')}}}>{owned(detail.id)?'Open library':cart.includes(detail.id)?'View bag':'Add to bag'} <ShoppingBag size={16}/></button></div><h3>Reviews</h3>{reviews.length?reviews.map(r=><p key={r.id}><b>{r.rating}/5</b> · {r.text}</p>):<p>No reviews yet.</p>}{owned(detail.id)&&<form className="reviewform" onSubmit={e=>{e.preventDefault();run(async()=>{await api('/products/'+detail.id+'/review',{method:'PUT',body:{rating:Number(rating),text:review}});openProduct(detail);setMsg('Review saved')})}}><select aria-label="Rating" value={rating} onChange={e=>setRating(e.target.value)}>{[5,4,3,2,1].map(i=><option key={i}>{i}</option>)}</select><input required placeholder="Write your review" value={review} onChange={e=>setReview(e.target.value)}/><button>Save review</button></form>}</>}
 {dialog==='cart'&&<><h2>Your bag</h2>{cartItems.map(p=><div className="row" key={p.id}><img src={p.image} alt=""/><div><b>{p.title}</b><p>{money(p.price)}</p></div><button className="icon" aria-label={'Remove '+p.title} onClick={()=>save('cart',cart.filter(i=>i!==p.id))}><Trash2 size={17}/></button></div>)}{cartItems.length?<><label className="coupon">Coupon code <input value={coupon} onChange={e=>setCoupon(e.target.value)} placeholder="Optional"/></label><div className="buy"><b>Subtotal {money(cartItems.reduce((sum,p)=>sum+p.price,0))}</b><button disabled={busy} className="primary" onClick={()=>run(async()=>{const r=await api('/checkout',{method:'POST',body:{productIds:cartItems.map(p=>p.id),coupon}});await api('/checkout/'+r.order.id+'/demo',{method:'POST'});save('cart',[]);setCoupon('');await refresh();go('My library');setMsg('Demo purchase complete')})}>Complete demo purchase</button></div></>:<Empty text="Your shopping bag is empty."/>}</>}
 </section></div>}{msg&&<div role="status" className="toast">{msg}<button onClick={()=>setMsg('')} aria-label="Dismiss notification"><X size={15}/></button></div>}</div>
}
function Empty({text}){return <div className="empty"><PackageOpen size={32}/><p>{text}</p></div>}
createRoot(document.getElementById('root')).render(<App/>);


