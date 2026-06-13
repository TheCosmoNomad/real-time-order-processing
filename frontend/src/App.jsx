import React, { useState, useEffect, useRef, useCallback } from 'react'

const ORDER_SERVICE_URL = 'http://localhost:8080/api/orders'
const ANALYTICS_URL = 'http://localhost:8083/api/analytics'

function App() {
  const [customerId, setCustomerId] = useState('cust-1')
  const [orders, setOrders] = useState([])
  const [analytics, setAnalytics] = useState({ totalOrders: 0, confirmedOrders: 0, failedOrders: 0 })
  const [items, setItems] = useState([{ productId: 'p1', quantity: 1, price: 29.99 }])
  const orderEmittersRef = useRef({})

  const addRow = () => {
    setItems([...items, { productId: 'p1', quantity: 1, price: 29.99 }])
  }

  const removeRow = (index) => {
    if (items.length > 1) {
      setItems(items.filter((_, i) => i !== index))
    }
  }

  const updateItem = (index, field, value) => {
    const updated = [...items]
    if (field === 'productId') {
      const priceMap = { p1: 29.99, p2: 49.99, p3: 9.99 }
      updated[index] = { ...updated[index], productId: value, price: priceMap[value] || 0 }
    } else if (field === 'quantity') {
      updated[index] = { ...updated[index], quantity: parseInt(value) || 0 }
    } else {
      updated[index] = { ...updated[index], [field]: value }
    }
    setItems(updated)
  }

  const openSSEConnection = useCallback((orderId) => {
    if (orderEmittersRef.current[orderId]) {
      orderEmittersRef.current[orderId].close()
    }

    const evtSource = new EventSource(`${ORDER_SERVICE_URL}/${orderId}/status`)

    evtSource.onmessage = (event) => {
      const data = JSON.parse(event.data)
      setOrders((prev) => {
        const exists = prev.find((o) => o.orderId === data.orderId)
        if (exists) {
          return prev.map((o) =>
            o.orderId === data.orderId ? { ...o, status: data.status } : o
          )
        }
        return [...prev, { orderId: data.orderId, status: data.status }]
      })
    }

    evtSource.onerror = () => {
      evtSource.close()
    }

    orderEmittersRef.current[orderId] = evtSource
  }, [])

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!customerId.trim()) return

    const orderData = { items: items }

    try {
      const res = await fetch(`${ORDER_SERVICE_URL}?customerId=${encodeURIComponent(customerId)}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(orderData),
      })
      const result = await res.json()
      const orderId = result.orderId

      setOrders((prev) => [
        { orderId, status: 'CREATED', customerId },
        ...prev.filter((o) => o.orderId !== orderId),
      ])

      openSSEConnection(orderId)
    } catch (err) {
      console.error('Failed to create order:', err)
    }
  }

  useEffect(() => {
    const interval = setInterval(async () => {
      try {
        const res = await fetch(ANALYTICS_URL)
        const data = await res.json()
        setAnalytics(data)
      } catch (err) {
        console.error('Failed to fetch analytics:', err)
      }
    }, 5000)
    return () => clearInterval(interval)
  }, [])

  useEffect(() => {
    return () => {
      Object.values(orderEmittersRef.current).forEach((es) => es.close())
    }
  }, [])

  const getStatusClass = (status) => {
    switch (status) {
      case 'CREATED': return 'status-created'
      case 'CONFIRMED': return 'status-confirmed'
      case 'FAILED': return 'status-failed'
      default: return ''
    }
  }

  return (
    <div className="container">
      <h1>Kafka Order Processing Demo</h1>

      <div className="card">
        <h2>Place Order</h2>
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Customer ID</label>
            <input
              type="text"
              value={customerId}
              onChange={(e) => setCustomerId(e.target.value)}
              placeholder="e.g. cust-1"
            />
          </div>

          <div className="items-list">
            {items.map((item, index) => (
              <div key={index} className="item-row">
                <input
                  type="text"
                  placeholder="Product ID"
                  value={item.productId}
                  onChange={(e) => updateItem(index, 'productId', e.target.value)}
                  style={{ maxWidth: 120 }}
                />
                <input
                  type="number"
                  placeholder="Qty"
                  value={item.quantity}
                  onChange={(e) => updateItem(index, 'quantity', e.target.value)}
                  style={{ maxWidth: 80 }}
                  min="1"
                />
                <span style={{ color: '#6c757d', minWidth: 60 }}>${item.price.toFixed(2)}</span>
                <button
                  type="button"
                  className="btn btn-danger"
                  onClick={() => removeRow(index)}
                >
                  Remove
                </button>
              </div>
            ))}
          </div>
          <p className="product-hint">Products: p1 ($29.99), p2 ($49.99), p3 ($9.99)</p>

          <div style={{ marginTop: 10, display: 'flex', gap: 10 }}>
            <button type="button" className="btn btn-secondary" onClick={addRow}>+ Add Item</button>
            <button type="submit" className="btn btn-primary">Place Order</button>
          </div>
        </form>
      </div>

      <div className="card">
        <h2>Order Status (Live via SSE)</h2>
        <div className="order-list">
          {orders.length === 0 ? (
            <div className="empty-state">No orders yet. Place an order above.</div>
          ) : (
            orders.map((order) => (
              <div key={order.orderId} className="order-item">
                <span className="order-id">{order.orderId.slice(0, 12)}...</span>
                <span>
                  <span style={{ marginRight: 8, color: '#6c757d' }}>{order.customerId}</span>
                  <span className={`status-display ${getStatusClass(order.status)}`} style={{ padding: '4px 10px', display: 'inline-block' }}>
                    {order.status}
                  </span>
                </span>
              </div>
            ))
          )}
        </div>
      </div>

      <div className="card">
        <h2>Analytics (updated every 5s)</h2>
        <div className="analytics-grid">
          <div className="analytics-item">
            <div className="number">{analytics.totalOrders}</div>
            <div className="label">Total Orders</div>
          </div>
          <div className="analytics-item">
            <div className="number" style={{ color: '#28a745' }}>{analytics.confirmedOrders}</div>
            <div className="label">Confirmed</div>
          </div>
          <div className="analytics-item">
            <div className="number" style={{ color: '#dc3545' }}>{analytics.failedOrders}</div>
            <div className="label">Failed</div>
          </div>
        </div>
      </div>
    </div>
  )
}

export default App
