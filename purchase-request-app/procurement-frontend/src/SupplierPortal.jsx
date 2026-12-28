import { useCallback, useEffect, useState } from 'react'

const emptyProduct = {
  productName: '', category: '', description: '', unitPrice: '',
  availableQuantity: '0', estimatedDeliveryDays: '1', active: true
}

export default function SupplierPortal({ authHeader, currentUser, activePage, setActivePage }) {
  const [profile, setProfile] = useState(null)
  const [products, setProducts] = useState([])
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [productForm, setProductForm] = useState(emptyProduct)
  const [editingId, setEditingId] = useState(null)
  const [rejectingId, setRejectingId] = useState(null)
  const [rejectionReason, setRejectionReason] = useState('')
  const [shipmentNotes, setShipmentNotes] = useState({})

  const request = useCallback(async (url, options = {}) => {
    const response = await fetch(url, {
      ...options,
      headers: {
        Authorization: authHeader,
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...(options.headers || {})
      }
    })
    if (!response.ok) {
      const text = await response.text()
      let message = text || `Request failed (${response.status})`
      try { const data = JSON.parse(text); message = data.message || data.error || message } catch {}
      throw new Error(message)
    }
    if (response.status === 204) return null
    return response.json()
  }, [authHeader])

  const loadPortal = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const [profileData, productData, orderData] = await Promise.all([
        request('/api/supplier-portal/profile'),
        request('/api/supplier-portal/products'),
        request('/api/purchase-orders')
      ])
      setProfile(profileData)
      setProducts(Array.isArray(productData) ? productData : [])
      setOrders(Array.isArray(orderData) ? orderData : [])
    } catch (err) {
      setError(err.message || 'Unable to load supplier portal.')
    } finally {
      setLoading(false)
    }
  }, [request])

  useEffect(() => { loadPortal() }, [loadPortal])

  async function saveProduct(event) {
    event.preventDefault()
    setSaving(true); setError(''); setMessage('')
    const payload = {
      ...productForm,
      unitPrice: Number(productForm.unitPrice),
      availableQuantity: Number(productForm.availableQuantity),
      estimatedDeliveryDays: Number(productForm.estimatedDeliveryDays)
    }
    try {
      if (editingId) await request(`/api/supplier-portal/products/${editingId}`, { method: 'PUT', body: JSON.stringify(payload) })
      else await request('/api/supplier-portal/products', { method: 'POST', body: JSON.stringify(payload) })
      setProductForm(emptyProduct); setEditingId(null); setMessage(editingId ? 'Product updated.' : 'Product added.')
      await loadPortal()
    } catch (err) { setError(err.message) }
    finally { setSaving(false) }
  }

  function editProduct(product) {
    setEditingId(product.productId)
    setProductForm({
      productName: product.productName || '', category: product.category || '', description: product.description || '',
      unitPrice: String(product.unitPrice ?? ''), availableQuantity: String(product.availableQuantity ?? 0),
      estimatedDeliveryDays: String(product.estimatedDeliveryDays ?? 1), active: product.active !== false
    })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  async function deleteProduct(product) {
    if (!window.confirm(`Remove ${product.productName} from your active catalogue?`)) return
    setError(''); setMessage('')
    try { await request(`/api/supplier-portal/products/${product.productId}`, { method: 'DELETE' }); setMessage('Product removed from the active catalogue.'); await loadPortal() }
    catch (err) { setError(err.message) }
  }

  async function updateOrder(order, status, comments) {
    setError(''); setMessage('')
    try {
      await request(`/api/purchase-orders/${order.purchaseOrderId}/status`, {
        method: 'PATCH', body: JSON.stringify({ status, comments: comments || '' })
      })
      setRejectingId(null); setRejectionReason('')
      setMessage(`${order.poNumber} updated to ${status.replaceAll('_', ' ').toLowerCase()}.`)
      await loadPortal()
    } catch (err) { setError(err.message) }
  }

  const activeProducts = products.filter(product => product.active)
  const pendingOrders = orders.filter(order => ['GENERATED', 'ACKNOWLEDGED', 'PLACED', 'SHIPPED', 'DELIVERY_REPORTED'].includes(order.status))
  // Purchase Orders is the supplier's order inbox/history. Once accepted,
  // an order moves out of this page and into Shipment Updates.
  const purchaseOrderStatuses = ['GENERATED', 'REJECTED', 'DELIVERED', 'COMPLETED']
  const shipmentStatuses = ['ACKNOWLEDGED', 'PLACED', 'SHIPPED', 'DELIVERY_REPORTED']
  const visibleOrders = activePage === 'Shipment Updates'
    ? orders.filter(order => shipmentStatuses.includes(order.status))
    : orders.filter(order => purchaseOrderStatuses.includes(order.status))

  if (loading) return <div className="supplier-portal-loading">Loading Supplier Portal…</div>

  return (
    <div className="supplier-portal">
      <div className="supplier-portal-heading">
        <div><span className="supplier-portal-eyebrow">SUPPLIER WORKSPACE</span><h1>{activePage === 'Dashboard' ? `Welcome, ${profile?.supplierName || currentUser?.fullName || 'Supplier'}` : activePage}</h1><p>Manage your catalogue and fulfil purchase orders assigned to your company.</p></div>
        <button className="refresh-button" onClick={loadPortal}>Refresh</button>
      </div>
      {error && <div className="login-error supplier-portal-alert">{error}</div>}
      {message && <div className="success-message supplier-portal-alert">{message}</div>}

      {activePage === 'Dashboard' && (
        <>
          <div className="supplier-portal-stats">
            <div className="stat-card"><span>Catalogue Products</span><strong>{activeProducts.length}</strong><small>Active products</small></div>
            <div className="stat-card"><span>Assigned Purchase Orders</span><strong>{orders.length}</strong><small>All order records</small></div>
            <div className="stat-card"><span>Action Required</span><strong>{pendingOrders.length}</strong><small>Orders awaiting supplier updates</small></div>
          </div>
          <div className="content-card supplier-portal-profile-card"><div><h3>Supplier Account</h3><p>{profile?.supplierName}</p></div><div className="supplier-profile-grid"><span><small>Contact person</small><strong>{profile?.contactPerson || '—'}</strong></span><span><small>Registered email</small><strong>{profile?.email || currentUser?.email}</strong></span><span><small>Category</small><strong>{profile?.category || '—'}</strong></span><span><small>Account status</small><strong className="supplier-active-text">{profile?.status || 'ACTIVE'}</strong></span></div></div>
        </>
      )}

      {activePage === 'Product Catalogue' && (
        <div className="supplier-catalogue-layout">
          <form className="content-card supplier-product-form" onSubmit={saveProduct}>
            <div className="card-heading"><div><h3>{editingId ? 'Edit Product' : 'Add Product'}</h3><p>Keep your prices and available stock up to date.</p></div></div>
            <label>Product name *</label><input required maxLength="160" value={productForm.productName} onChange={e => setProductForm({ ...productForm, productName: e.target.value })} placeholder="e.g. Office Printer" />
            <label>Category *</label><input required value={productForm.category} onChange={e => setProductForm({ ...productForm, category: e.target.value })} placeholder="e.g. Electronics" />
            <label>Description</label><textarea rows="3" maxLength="1000" value={productForm.description} onChange={e => setProductForm({ ...productForm, description: e.target.value })} placeholder="Product specifications or details" />
            <div className="supplier-product-fields"><div><label>Unit price (₹) *</label><input type="number" min="0.01" step="0.01" required value={productForm.unitPrice} onChange={e => setProductForm({ ...productForm, unitPrice: e.target.value })} /></div><div><label>Available quantity *</label><input type="number" min="0" step="1" required value={productForm.availableQuantity} onChange={e => setProductForm({ ...productForm, availableQuantity: e.target.value })} /></div></div>
            <label>Estimated delivery (days) *</label><input type="number" min="1" step="1" required value={productForm.estimatedDeliveryDays} onChange={e => setProductForm({ ...productForm, estimatedDeliveryDays: e.target.value })} />
            <div className="supplier-product-form-actions"><button className="primary-button" disabled={saving}>{saving ? 'Saving…' : editingId ? 'Save Changes' : 'Add Product'}</button>{editingId && <button type="button" className="refresh-button" onClick={() => { setEditingId(null); setProductForm(emptyProduct) }}>Cancel</button>}</div>
          </form>
          <div className="content-card supplier-product-list"><div className="card-heading"><div><h3>Your Products</h3><p>{products.length} product records</p></div></div>
            {products.length === 0 ? <p className="no-records">No products added yet. Add your first product using the form.</p> : <div className="table-wrapper"><table className="request-table"><thead><tr><th>Product</th><th>Category</th><th>Unit price</th><th>Stock</th><th>Delivery</th><th>Status</th><th>Actions</th></tr></thead><tbody>{products.map(product => <tr key={product.productId}><td><strong>{product.productName}</strong><small className="supplier-product-description">{product.description}</small></td><td>{product.category}</td><td>₹{Number(product.unitPrice).toLocaleString('en-IN', { minimumFractionDigits: 2 })}</td><td>{product.availableQuantity}</td><td>{product.estimatedDeliveryDays} days</td><td><span className={`request-status ${product.active ? 'approved' : 'rejected'}`}>{product.active ? 'ACTIVE' : 'INACTIVE'}</span></td><td><div className="table-actions"><button onClick={() => editProduct(product)}>Edit</button>{product.active && <button onClick={() => deleteProduct(product)}>Remove</button>}</div></td></tr>)}</tbody></table></div>}
          </div>
        </div>
      )}

      {['Purchase Orders', 'Shipment Updates'].includes(activePage) && (
        <div className="supplier-order-list">
          {activePage === 'Purchase Orders' && <div className="supplier-workflow-hint">New orders waiting for your acknowledgement appear here. After you accept an order, Procurement initiates payment. Confirm receipt of payment before the order moves to fulfilment.</div>}
          {activePage === 'Shipment Updates' && <div className="supplier-workflow-hint">After acknowledging an order, confirm receipt of the initiated payment. Once confirmed, the order is placed and you can update shipment and delivery progress.</div>}
          {visibleOrders.length === 0 ? <div className="content-card no-records">{activePage === 'Purchase Orders' ? 'No new or completed purchase orders to display.' : 'No accepted orders currently require shipment updates.'}</div> : visibleOrders.map(order => (
            <article className="content-card supplier-order-card" key={order.purchaseOrderId}>
              <div className="supplier-order-top"><div><span className="supplier-portal-eyebrow">{order.poNumber}</span><h3>{order.itemName}</h3><p>PR-{String(order.requestNumber ?? order.requestId).padStart(4, '0')} · {order.quantity} units · {order.department || '—'}</p></div><span className={`request-status ${['COMPLETED','DELIVERED'].includes(order.status) ? 'approved' : order.status === 'REJECTED' ? 'rejected' : 'pending'}`}>{order.status.replaceAll('_', ' ')}</span></div>
              <div className="supplier-order-details"><span><small>Requester</small><strong>{order.requesterName || '—'}</strong></span><span><small>Order value</small><strong>₹{Number(order.totalAmount || 0).toLocaleString('en-IN', { minimumFractionDigits: 2 })}</strong></span><span><small>Expected delivery</small><strong>{order.expectedDeliveryDate || 'Not specified'}</strong></span><span><small>Placed</small><strong>{order.orderPlacedAt ? new Date(order.orderPlacedAt).toLocaleDateString('en-IN') : '—'}</strong></span></div>
              {['GENERATED','ACKNOWLEDGED','PLACED','SHIPPED'].includes(order.status) && <div className="supplier-order-actions">
                {order.status === 'GENERATED' && <><button className="primary-button" onClick={() => updateOrder(order, 'ACKNOWLEDGED', 'Purchase order accepted by supplier.')}>Accept Order</button><button className="danger-button" onClick={() => { setRejectingId(order.purchaseOrderId); setRejectionReason('') }}>Reject Order</button></>}
                {order.status === 'ACKNOWLEDGED' && order.paymentStatus === 'INITIATED' && <button className="primary-button" onClick={async () => { try { await request(`/api/purchase-orders/${order.purchaseOrderId}/payment/confirm`, { method: 'POST', body: JSON.stringify({ comments: 'Supplier confirmed receipt of payment.' }) }); setMessage('Payment receipt confirmed. The purchase order is now placed.'); await loadPortal() } catch (err) { setError(err.message) } }}>Confirm Payment Received</button>}
                {order.status === 'PLACED' && <><input placeholder="Dispatch / tracking details (optional)" value={shipmentNotes[order.purchaseOrderId] || ''} onChange={e => setShipmentNotes({ ...shipmentNotes, [order.purchaseOrderId]: e.target.value })} /><button className="primary-button" onClick={() => updateOrder(order, 'SHIPPED', shipmentNotes[order.purchaseOrderId] || 'Shipment dispatched by supplier.')}>Mark as Shipped</button></>}
                {order.status === 'SHIPPED' && <><input placeholder="Delivery confirmation / notes" value={shipmentNotes[order.purchaseOrderId] || ''} onChange={e => setShipmentNotes({ ...shipmentNotes, [order.purchaseOrderId]: e.target.value })} /><button className="primary-button" onClick={() => updateOrder(order, 'DELIVERY_REPORTED', shipmentNotes[order.purchaseOrderId] || 'Supplier reported delivery.')}>Report Delivered</button></>}
              </div>}
              {order.status === 'ACKNOWLEDGED' && order.paymentStatus === 'NOT_INITIATED' && <p className="form-hint">Your acceptance is recorded. Payment is awaiting initiation by Procurement.</p>}
              {order.paymentStatus && order.paymentStatus !== 'NOT_INITIATED' && <p className="form-hint">Payment: {order.paymentStatus.replaceAll('_', ' ')}{order.paymentReference ? ` · Reference: ${order.paymentReference}` : ''}</p>}
              {rejectingId === order.purchaseOrderId && <div className="supplier-reject-panel"><label>Reason for rejecting this purchase order *</label><textarea rows="3" value={rejectionReason} onChange={e => setRejectionReason(e.target.value)} placeholder="Explain why your company cannot fulfil this order." /><div><button className="danger-button" disabled={!rejectionReason.trim()} onClick={() => updateOrder(order, 'REJECTED', rejectionReason.trim())}>Submit Rejection</button><button className="refresh-button" onClick={() => setRejectingId(null)}>Cancel</button></div></div>}
            </article>
          ))}
        </div>
      )}

      {activePage === 'Profile' && profile && <div className="content-card supplier-profile-page"><h3>Company Profile</h3><div className="supplier-profile-grid"><span><small>Supplier name</small><strong>{profile.supplierName}</strong></span><span><small>Contact person</small><strong>{profile.contactPerson}</strong></span><span><small>Email</small><strong>{profile.email}</strong></span><span><small>Phone</small><strong>{profile.phone}</strong></span><span><small>Category</small><strong>{profile.category}</strong></span><span><small>Address</small><strong>{profile.address}</strong></span></div><p className="form-hint">To change registered company details, contact the procurement administrator.</p></div>}
    </div>
  )
}
