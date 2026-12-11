import React, { useCallback, useEffect, useId, useRef, useState } from "react";
import "./dashboard.css";

const money = (value) => new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 2 }).format(Number(value) || 0);
const date = (value) => value ? new Date(value).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" }) : "—";
const pathId = (id) => encodeURIComponent(id);
const categoryName = (value) => typeof value === "string" ? value : value.name;

function Pill({ children }) {
  return <span className={'db-pill db-pill-' + String(children).toLowerCase()}>{children}</span>;
}
function Empty({ children }) {
  return <div className="db-empty">{children}</div>;
}
function Section({ title, aside, children }) {
  return <section className="db-panel"><header><h2>{title}</h2>{aside}</header>{children}</section>;
}
function FormField({ title, children }) {
  return <label className="db-field"><span>{title}</span>{children}</label>;
}
function Modal({ title, close, children }) {
  const dialog = useRef(null);
  const labelId = useId();
  useEffect(() => {
    const node = dialog.current;
    node.showModal();
    return () => node.close();
  }, []);
  return <dialog ref={dialog} className="db-modal" aria-labelledby={labelId} onCancel={event => {event.preventDefault(); close();}}>
    <div className="db-modal-head"><h2 id={labelId}>{title}</h2><button type="button" aria-label="Close dialog" className="db-close" onClick={close}>×</button></div>
    {children}
  </dialog>;
}
function ListingForm({ product, categories, submit, close, busy }) {
  async function save(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    for (const name of ["thumbnail", "file"]) if (!form.get(name)?.size) form.delete(name);
    form.set("status", event.nativeEvent.submitter?.value || "draft");
    await submit(form);
  }
  return <Modal title={product ? "Edit product" : "New product"} close={close}><form className="db-form" onSubmit={save}>
    <FormField title="Product title"><input autoFocus required maxLength={120} name="title" defaultValue={product?.title} /></FormField>
    <FormField title="Description"><textarea required name="description" rows="4" maxLength={5000} defaultValue={product?.description} /></FormField>
    <div className="db-fields"><FormField title="Category"><select required name="category" defaultValue={product?.category || ""}><option value="" disabled>Select category</option>{categories.map(c=><option key={c}>{c}</option>)}</select></FormField>
    <FormField title="Price (₹)"><input required type="number" min="1" step="1" name="price" defaultValue={product?.price} /></FormField></div>
    <FormField title="Tags, separated by commas"><input name="tags" maxLength={400} defaultValue={product?.tags?.join(", ")} /></FormField>
    <FormField title={product ? "Replace preview image" : "Preview image"}><input type="file" name="thumbnail" required={!product} accept="image/png,image/jpeg,image/webp" /></FormField>
    <FormField title={product ? "Replace downloadable file" : "Downloadable file"}><input type="file" name="file" required={!product} /></FormField>
    <div className="db-actions"><button disabled={busy} className="db-btn" value="draft">Save draft</button><button disabled={busy} className="db-btn db-primary" value="pending">Submit for approval</button></div>
  </form></Modal>;
}
function Listings({ products, admin, edit, moderate, remove, busy }) {
  const [status, setStatus] = useState("");
  const [query, setQuery] = useState("");
  const rows = products.filter(p=>(!status || p.status===status) && p.title.toLowerCase().includes(query.toLowerCase()));
  return <Section title={admin ? "Marketplace listings" : "Your products"}><div className="db-filters">
    <input type="search" placeholder="Search products" aria-label="Search dashboard products" value={query} onChange={e=>setQuery(e.target.value)} />
    <select aria-label="Filter listing status" value={status} onChange={e=>setStatus(e.target.value)}><option value="">All statuses</option>{["draft","pending","published","rejected","removed"].map(s=><option key={s}>{s}</option>)}</select>
  </div>{!rows.length ? <Empty>No matching products.</Empty> : <div className="db-list">{rows.map(p=><article className="db-row" key={p.id}>
    {p.image && <img className="db-thumb" src={p.image} alt="" />}
    <div className="db-grow"><strong>{p.title}</strong><small>{p.category} · {money(p.price)}</small></div><Pill>{p.status}</Pill>
    <div className="db-row-actions">{admin ? <>
      {p.status==="pending" && <><button disabled={busy} onClick={()=>moderate(p,"published")}>Approve</button><button disabled={busy} onClick={()=>moderate(p,"rejected")}>Reject</button></>}
      {p.status==="published" && <button disabled={busy} onClick={()=>moderate(p,"removed")}>Remove</button>}
    </> : <><button disabled={busy} onClick={()=>edit(p)}>Edit</button>{p.status!=="removed" && <button disabled={busy} onClick={()=>remove(p)}>Remove</button>}</>}</div>
  </article>)}</div>}</Section>;
}
function Users({ users, update, busy, current }) {
  const [query,setQuery]=useState("");
  const rows=users.filter(u=>[u.name,u.email,u.role].join(" ").toLowerCase().includes(query.toLowerCase()));
  return <Section title="Accounts"><div className="db-filters"><input type="search" aria-label="Search accounts" placeholder="Search accounts" value={query} onChange={e=>setQuery(e.target.value)} /></div>{rows.map(u=><article key={u.id} className="db-row"><div className="db-grow"><strong>{u.name}</strong><small>{u.email || u.username || "No email"} · {u.role}</small></div><Pill>{u.disabled ? "Disabled" : u.verified ? "Verified" : "Active"}</Pill><div className="db-row-actions">
    {u.role==="creator" && <button disabled={busy} onClick={()=>update(u,{verified:!u.verified})}>{u.verified ? "Unverify" : "Verify creator"}</button>}
    {u.id!==current && u.role!=="admin" && <button disabled={busy} onClick={()=>update(u,{disabled:!u.disabled})}>{u.disabled ? "Enable" : "Disable"}</button>}</div></article>)}{!rows.length && <Empty>No matching accounts.</Empty>}</Section>;
}
function Categories({ categories, add, remove, busy }) {
  return <Section title="Product categories"><form className="db-inline" onSubmit={async e=>{e.preventDefault(); const form=e.currentTarget; if(await add(new FormData(form).get("name").trim())) form.reset();}}>
    <input name="name" required maxLength="60" aria-label="New category name" placeholder="Category name" /><button className="db-btn db-primary" disabled={busy}>Add category</button></form>
    {categories.map(name=><div className="db-row" key={name}><strong className="db-grow">{name}</strong><button className="db-btn" disabled={busy} onClick={()=>remove(name)}>Remove</button></div>)}</Section>;
}
// Fills gaps so the time axis is continuous: the last `count` months up to now
function monthSeries(rows, field, count = 12) {
  const byMonth = Object.fromEntries((rows || []).map(r => [r.month, Number(r[field]) || 0]));
  const now = new Date();
  return Array.from({ length: count }, (_, i) => {
    const d = new Date(now.getFullYear(), now.getMonth() - (count - 1 - i), 1);
    const key = d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0");
    return { key, label: d.toLocaleDateString("en-IN", { month: "short" }), year: d.getFullYear(), value: byMonth[key] || 0 };
  });
}
function MonthChart({ title, rows, field, empty }) {
  const data = monthSeries(rows, field);
  const total = data.reduce((sum, m) => sum + m.value, 0);
  const peak = Math.max(...data.map(m => m.value));
  const [table, setTable] = useState(false);
  return <Section title={title} aside={total > 0 && <button className="db-btn" onClick={() => setTable(!table)}>{table ? "Show chart" : "Show table"}</button>}>
    {total === 0 ? <Empty>{empty}</Empty> : table
      ? <table className="db-table"><thead><tr><th>Month</th><th>Amount</th></tr></thead><tbody>{data.map(m => <tr key={m.key}><td>{m.label} {m.year}</td><td>{money(m.value)}</td></tr>)}</tbody></table>
      : <><p className="db-chart-total"><strong>{money(total)}</strong> in the last 12 months · best month {money(peak)}</p>
        <div className="db-columns" role="list" aria-label={title}>{data.map(m => <div role="listitem" tabIndex={0} key={m.key} className="db-col" aria-label={m.label + " " + m.year + ": " + money(m.value)}>
          <span className="db-tip">{m.label} {m.year}<b>{money(m.value)}</b></span>
          <div className="db-col-track"><i style={{ height: (m.value / peak * 100) + "%" }} /></div>
          <small>{m.label}</small>
        </div>)}</div></>}
  </Section>;
}
function ShareBars({ title, rows, empty, unit = "sold" }) {
  const list = (rows || []).slice(0, 6);
  const total = (rows || []).reduce((sum, r) => sum + Number(r.gross), 0);
  const peak = Math.max(1, ...list.map(r => Number(r.gross)));
  return <Section title={title}>{list.length ? list.map(r => <div className="db-share" key={r.name} title={r.name + ": " + money(r.gross) + " · " + r.sales + " " + unit}>
    <div className="db-share-head"><strong>{r.name}</strong><span>{money(r.gross)} <small>{total ? Math.round(Number(r.gross) / total * 100) : 0}% · {r.sales} {unit}</small></span></div>
    <div className="db-bar"><i style={{ width: (Number(r.gross) / peak * 100) + "%" }} /></div>
  </div>) : <Empty>{empty}</Empty>}</Section>;
}
function Metrics({ items }) {
  return <div className="db-metrics">{items.map(([title, value, note]) => <div key={title}><small>{title}</small><strong>{value ?? 0}</strong>{note && <small>{note}</small>}</div>)}</div>;
}
function Overview({ stats, admin }) {
  const rating = stats.averageRating == null ? "—" : Number(stats.averageRating).toFixed(1) + " / 5";
  const metrics = admin ? [
    ["Transaction volume", money(stats.gross), stats.paidOrders + " paid orders"],
    ["Platform commission", money(stats.commission)],
    ["Creator earnings", money(stats.earnings)],
    ["Average order", money(stats.averageOrder)],
    ["Registered users", stats.usersCount, stats.creatorsCount + " creators"],
    ["Buying customers", stats.customersCount],
    ["Published products", stats.publishedCount],
    ["Pending payouts", money(stats.pendingPayouts)],
    ["Refunded orders", stats.refunds],
  ] : [
    ["Your earnings", money(stats.earnings), "after " + money(stats.commission) + " commission"],
    ["Available payout", money(stats.available), Number(stats.pendingPayouts) > 0 ? money(stats.pendingPayouts) + " pending" : null],
    ["Gross sales", money(stats.gross), stats.sales + " items sold"],
    ["Customers", stats.customersCount, stats.paidOrders + " orders"],
    ["Average order", money(stats.averageOrder)],
    ["Average rating", rating, (stats.reviews?.length || 0) + " reviews"],
    ["Published products", stats.publishedCount],
    ["Refunded orders", stats.refunds],
  ];
  const products = (stats.products || []).filter(p => p.sales > 0).map(p => ({ name: p.title, sales: p.sales, gross: p.gross })).sort((a, b) => b.gross - a.gross);
  return <>
    <Metrics items={metrics} />
    <MonthChart title={admin ? "Monthly transaction volume" : "Monthly earnings"} rows={stats.monthly} field={admin ? "gross" : "earnings"} empty="Monthly totals appear after the first sale." />
    <div className="db-split">
      <ShareBars title="Top products" rows={products} empty="No product sales yet." />
      {admin ? <ShareBars title="Top creators" rows={stats.creators} empty="No creator sales yet." />
             : <ShareBars title="Sales by category" rows={stats.categories} empty="No category sales yet." />}
    </div>
    {admin && <ShareBars title="Sales by category" rows={stats.categories} empty="No category sales yet." />}
  </>;
}
function CustomerOverview({ stats }) {
  return <>
    <Metrics items={[
      ["Total spent", money(stats.spent), stats.paidOrders + " paid orders"],
      ["Assets owned", stats.itemsOwned],
      ["Saved with coupons", money(stats.saved)],
      ["Average order", money(stats.averageOrder)],
      ["Reviews written", stats.reviews],
      ["Refunded orders", stats.refunds],
    ]} />
    <MonthChart title="Monthly spending" rows={stats.monthly} field="gross" empty="Your monthly spending appears after your first purchase." />
    <div className="db-split">
      <ShareBars title="Spending by category" rows={stats.categories} unit="bought" empty="No purchases yet." />
      <ShareBars title="Favourite creators" rows={stats.creators} unit="bought" empty="No purchases yet." />
    </div>
    <Section title="Recent orders">{stats.recent?.length ? stats.recent.map(o => <div className="db-row" key={o.id}><div className="db-grow"><strong>{o.items?.map(i => i.title).join(", ") || o.id}</strong><small>{date(o.createdAt)}</small></div><strong>{money(o.total)}</strong><Pill>{o.refundStatus || o.status}</Pill></div>) : <Empty>You haven’t placed any orders yet.</Empty>}</Section>
  </>;
}
function CustomerDashboard({ user, api, notify }) {
  const [stats, setStats] = useState(null), [error, setError] = useState(""), [tab, setTab] = useState("Overview"), [busy, setBusy] = useState(false);
  const load = useCallback(() => api("/analytics/me").then(s => { setStats(s); setError(""); }).catch(e => setError(e.message)), [api]);
  useEffect(() => { load(); }, [load, user.id]);
  async function saveProfile(event) {
    event.preventDefault();
    setBusy(true);
    try { await api("/profile", { method: "PATCH", body: Object.fromEntries(new FormData(event.currentTarget)) }); notify?.("Profile saved."); }
    catch (e) { notify?.(e.message); } finally { setBusy(false); }
  }
  return <div className="db-workspace"><header className="db-head"><div><small>{user.name}</small><h1>My dashboard</h1></div></header>
    <nav className="db-nav" aria-label="Dashboard sections">{["Overview", "Profile"].map(t => <button key={t} aria-current={t === tab ? "page" : undefined} onClick={() => setTab(t)}>{t}</button>)}</nav>
    {error && <div role="alert" className="db-error">{error} <button className="db-btn" onClick={load}>Retry</button></div>}
    {tab === "Overview" && (!stats ? !error && <Empty>Loading your dashboard…</Empty> : <div className="db-content"><CustomerOverview stats={stats} /></div>)}
    {tab === "Profile" && <div className="db-content"><Section title="Profile details"><form className="db-form" onSubmit={saveProfile}><FormField title="Display name"><input required maxLength={80} name="name" defaultValue={user.name} /></FormField><FormField title="Bio"><textarea rows={4} name="bio" maxLength={1000} defaultValue={user.bio} /></FormField><button disabled={busy} className="db-btn db-primary">Save profile</button></form></Section></div>}
  </div>;
}
function Coupons({stats,products,busy,run,admin}) {
  const [type,setType]=useState("percent");
  return <><Section title="Create coupon"><form className="db-form" onSubmit={async e=>{e.preventDefault();const form=e.currentTarget;const data=Object.fromEntries(new FormData(form)); if(await run("/coupons","POST",data,"Coupon created.")){form.reset();setType("percent");}}}>
    <div className="db-fields"><FormField title="Coupon code"><input name="code" required maxLength={40} placeholder="STUDIO10" /></FormField><FormField title="Discount type"><select name="type" value={type} onChange={e=>setType(e.target.value)}><option value="percent">Percentage</option><option value="fixed">Fixed amount</option></select></FormField></div>
    <div className="db-fields"><FormField title={type==="percent" ? "Discount (%)" : "Discount (₹)"}><input name="value" type="number" min="1" max={type==="percent"?100:undefined} required /></FormField><FormField title="Product"><select name="productId"><option value="">{admin ? "All products" : "All your products"}</option>{products.filter(p=>p.status==="published").map(p=><option key={p.id} value={p.id}>{p.title}</option>)}</select></FormField></div>
    <div className="db-fields"><FormField title="Expiration (optional)"><input name="expiresAt" type="date" /></FormField><FormField title="Usage limit (optional)"><input name="limit" type="number" min="1" /></FormField><FormField title="Minimum spend (₹)"><input name="minimum" type="number" min="0" defaultValue="0" /></FormField></div>
    <button className="db-btn db-primary" disabled={busy}>Create coupon</button>
  </form></Section><Section title="Coupons">{stats.coupons?.length ? stats.coupons.map(c=><div className="db-row" key={c.id}><div className="db-grow"><strong>{c.code}</strong><small>{c.type==="percent" ? c.value+"%" : money(c.value)} off{c.expiresAt && " · Expires "+date(c.expiresAt)}</small></div><button className="db-btn" disabled={busy} onClick={()=>run("/coupons/"+pathId(c.id),"DELETE",undefined,"Coupon removed.")}>Remove</button></div>) : <Empty>No coupons yet.</Empty>}</Section></>;
}
function Payouts({stats,admin,busy,run}) {
  return <>{!admin && <Section title="Request a payout"><p>Available balance <strong>{money(stats.available)}</strong></p><form className="db-inline" onSubmit={async e=>{e.preventDefault();const form=e.currentTarget;if(await run("/payouts","POST",{amount:Number(new FormData(form).get("amount"))},"Payout requested."))form.reset();}}><input required type="number" name="amount" aria-label="Payout amount in rupees" placeholder="Amount (₹)" min=".01" step=".01" max={stats.available} /><button disabled={busy || !stats.available} className="db-btn db-primary">Request payout</button></form></Section>}
    <Section title="Payout history">{stats.payouts?.length ? stats.payouts.map(p=><div className="db-row" key={p.id}><div className="db-grow"><strong>{money(p.amount)}</strong><small>{admin && (p.creator || p.creatorId)+" · "}{date(p.createdAt)}</small></div><Pill>{p.status}</Pill>{admin && ["pending","requested"].includes(p.status) && <div className="db-row-actions">{["paid","rejected"].map(s=><button key={s} disabled={busy} onClick={()=>run("/payouts/"+pathId(p.id),"PATCH",{status:s},"Payout updated.")}>{s==="paid"?"Mark paid":"Reject"}</button>)}</div>}</div>) : <Empty>No payout requests yet.</Empty>}</Section></>;
}
function exportOrders(orders) {
  const escape = v => '"' + String(v ?? "").replace(/^[=+@-]/, c=>"'"+c).replaceAll('"','""') + '"';
  const lines=[["Order","Date","Status","Products","Total (INR)"],...orders.map(o=>[o.id,o.createdAt,o.status,o.items?.map(i=>i.title).join(", "),o.total])];
  const url=URL.createObjectURL(new Blob([lines.map(row=>row.map(escape).join(",")).join("\r\n")],{type:"text/csv;charset=utf-8"}));
  const link=document.createElement("a");link.href=url;link.download="creatorhub-sales.csv";link.click();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
function Transactions({stats,admin,busy,run}){
  const orders=stats.orders||[];
  return <Section title="Sales history" aside={<button className="db-btn" onClick={()=>exportOrders(orders)}>Export CSV</button>}>{orders.length?orders.map(o=><div className="db-row" key={o.id}><div className="db-grow"><strong>{o.items?.map(i=>i.title).join(", ") || o.id}</strong><small>{date(o.createdAt)} · {o.id}</small>{o.refundReason && <small>Refund request · {o.refundReason}</small>}</div><strong>{money(o.total)}</strong><Pill>{o.refundStatus || o.status}</Pill>{admin && ["pending","requested"].includes(o.refundStatus) && <div className="db-row-actions">{[true,false].map(approved=><button disabled={busy} key={String(approved)} onClick={()=>run("/orders/"+pathId(o.id)+"/refund","PATCH",{approved},"Refund decision saved.")}>{approved?"Approve refund":"Decline"}</button>)}</div>}</div>):<Empty>No orders yet.</Empty>}</Section>;
}
export default function Dashboard(props) {
  return props.user.role==="customer" ? <CustomerDashboard {...props}/> : <Workspace {...props}/>;
}
function Workspace({user,api,notify,refresh,categories:initialCategories=[]}) {
  const admin=user.role==="admin";
  const [tab,setTab]=useState("Overview"),[manage,setManage]=useState(null),[stats,setStats]=useState(null),[error,setError]=useState(""),[busy,setBusy]=useState(false),[editor,setEditor]=useState(undefined);
  const load=useCallback(async()=>{const [m,s]=await Promise.all([api("/manage"),api("/analytics")]);setManage(m);setStats(s);setError("");},[api,user.id]);
  useEffect(()=>{load().catch(e=>setError(e.message));},[load]);
  async function run(path,method,body,message){
    if(busy)return false;
    setBusy(true);
    try{await api(path,{method,body});await load();await refresh?.();notify?.(message);return true;}catch(e){setError(e.message);notify?.(e.message);return false;}finally{setBusy(false);}
  }
  const products=manage?.products||[], categories=(manage?.categories||initialCategories).map(categoryName);
  const tabs=["Overview","Products","Transactions","Payouts","Coupons","Reviews",...(admin?["Accounts","Categories"]:[]),"Profile"];
  return <div className="db-workspace"><header className="db-head"><div><small>{user.name}</small><h1>{admin?"Marketplace admin":"Creator studio"}</h1></div>{!admin && <button className="db-btn db-primary" onClick={()=>setEditor(null)}>＋ New product</button>}</header>
    <nav className="db-nav" aria-label="Dashboard sections">{tabs.map(t=><button key={t} aria-current={t===tab?"page":undefined} onClick={()=>setTab(t)}>{t}</button>)}</nav>
    {error && <div role="alert" className="db-error">{error} <button className="db-btn" onClick={()=>load().catch(e=>setError(e.message))}>Retry</button></div>}
    {!manage||!stats ? !error && <Empty>Loading workspace…</Empty> : <div className="db-content">
      {tab==="Overview" && <Overview stats={stats} admin={admin}/>}
      {tab==="Products" && <Listings products={products} busy={busy} admin={admin} edit={setEditor} moderate={(p,status)=>run("/moderate/"+pathId(p.id),"PATCH",{status},"Product updated.")} remove={p=>{if(window.confirm("Remove "+p.title+" from your catalog?"))run("/products/"+pathId(p.id),"DELETE",undefined,"Product removed.");}}/>}
      {tab==="Coupons" && <Coupons {...{stats,products,admin,busy,run}}/>}
      {tab==="Transactions" && <Transactions {...{stats,admin,busy,run}}/>}
      {tab==="Payouts" && <Payouts {...{stats,admin,busy,run}}/>}
      {tab==="Reviews" && <Section title="Customer reviews">{stats.reviews?.length ? stats.reviews.map(r=><div key={r.id} className="db-row"><div className="db-grow"><strong>{products.find(p=>p.id===r.productId)?.title || "Product review"}</strong><small>{r.name} · {r.rating}/5</small><p>{r.text}</p></div>{admin && <button className="db-btn" disabled={busy} onClick={()=>run("/reviews/"+pathId(r.id),"DELETE",undefined,"Review removed.")}>Remove</button>}</div>):<Empty>No customer reviews yet.</Empty>}</Section>}
      {tab==="Accounts" && admin && <Users users={manage.users||[]} busy={busy} current={user.id} update={(u,body)=>run("/users/"+pathId(u.id),"PATCH",body,"Account updated.")}/>}
      {tab==="Categories" && admin && <Categories categories={categories} busy={busy} add={name=>run("/categories","POST",{name},"Category added.")} remove={name=>run("/categories/"+pathId(name),"DELETE",undefined,"Category removed.")}/>}
      {tab==="Profile" && <Section title="Profile details"><form className="db-form" onSubmit={e=>{e.preventDefault();run("/profile","PATCH",Object.fromEntries(new FormData(e.currentTarget)),"Profile saved.");}}><FormField title="Display name"><input required maxLength={80} name="name" defaultValue={user.name}/></FormField><FormField title="Bio"><textarea rows={4} name="bio" maxLength={1000} defaultValue={user.bio}/></FormField><button disabled={busy} className="db-btn db-primary">Save profile</button></form></Section>}
    </div>}
    {editor!==undefined && <ListingForm product={editor} categories={categories} busy={busy} close={()=>setEditor(undefined)} submit={async data=>{if(await run(editor?"/products/"+pathId(editor.id):"/products",editor?"PATCH":"POST",data,"Product saved.")){setEditor(undefined);setTab("Products");}}}/>}
  </div>;
}

