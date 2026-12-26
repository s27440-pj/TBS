import { useState, useEffect } from 'react';

// do zmiany jeli będziemy chcieli otwierać z Kali Linuxa na Virtual Boxie
const API_URL = 'http://localhost:8080/api';

export default function App() {
  const [user, setUser] = useState(null);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [loginError, setLoginError] = useState('');

  // Króliki i wyszukiwarka
  const [rabbits, setRabbits] = useState([]);
  const [search, setSearch] = useState('');
  const [newRabbit, setNewRabbit] = useState({ name: '', breed: '', health_notes: '' });
  const [editingRabbit, setEditingRabbit] = useState(null);

  // Sugestie
  const [suggestions, setSuggestions] = useState([]);
  const [selectedRabbitId, setSelectedRabbitId] = useState('');
  const [suggestionContent, setSuggestionContent] = useState('');

  // Pobieranie danych po zalogowaniu
  useEffect(() => {
    if (user) {
      fetchRabbits('');
      fetchSuggestions();
    }
  }, [user]);

  const handleLogin = async (e) => {
    e.preventDefault();
    setLoginError('');
    const res = await fetch(`${API_URL}/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({ username, password }),
    });
    if (res.ok) {
      const data = await res.json();
      setUser(data);
    } else {
      setLoginError('Błędny login lub hasło');
    }
  };

  const fetchRabbits = async (query) => {
    const res = await fetch(`${API_URL}/rabbits?search=${encodeURIComponent(query)}`, {
      credentials: 'include'
    });
    if (res.ok) {
      const data = await res.json();
      setRabbits(data);
      if (data.length > 0 && !selectedRabbitId) {
        setSelectedRabbitId(data[0].ID || data[0].id);
      }
    }
  };

  const fetchSuggestions = async () => {
    const res = await fetch(`${API_URL}/suggestions`, {
      credentials: 'include'
    });
    if (res.ok) {
      setSuggestions(await res.json());
    }
  };

  // Akcje ADMINA (ukryte tylko w UI!)
  const handleAddRabbit = async (e) => {
    e.preventDefault();
    await fetch(`${API_URL}/rabbits`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify(newRabbit),
    });
    setNewRabbit({ name: '', breed: '', health_notes: '' });
    fetchRabbits(search);
  };

  const handleUpdateRabbit = async (e) => {
    e.preventDefault();
    const id = editingRabbit.ID || editingRabbit.id;
    await fetch(`${API_URL}/rabbits/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({
        name: editingRabbit.NAME || editingRabbit.name,
        breed: editingRabbit.BREED || editingRabbit.breed,
        health_notes: editingRabbit.HEALTH_NOTES || editingRabbit.health_notes,
      }),
    });
    setEditingRabbit(null);
    fetchRabbits(search);
  };

  const handleDeleteRabbit = async (id) => {
    await fetch(`${API_URL}/rabbits/${id}`, { method: 'DELETE', credentials: 'include' });
    fetchRabbits(search);
  };

  // Akcja PRACOWNIKA (wysyła authorId wprost z klienta -> podatne na IDOR w Burpie)
  const handleAddSuggestion = async (e) => {
    e.preventDefault();
    await fetch(`${API_URL}/suggestions`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({
        rabbitId: Number(selectedRabbitId),
        authorId: user.ID || user.id,
        content: suggestionContent,
      }),
    });
    setSuggestionContent('');
    fetchSuggestions();
  };

  // ================= WIDOK LOGOWANIA =================
  if (!user) {
    return (
      <div style={{ padding: '20px', fontFamily: 'sans-serif' }}>
        <h2>Uszakowo - Ewidencja Królików</h2>
        <form onSubmit={handleLogin}>
          <div>
            <input
              placeholder="Login"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
            />
          </div>
          <div>
            <input
              type="password"
              placeholder="Hasło"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>
          <button type="submit">Zaloguj</button>
        </form>
        {loginError && <p style={{ color: 'red' }}>{loginError}</p>}
        <hr />
        <small>Konta testowe: admin/admin123, pracownik1/haslo1, pracownik2/haslo2, wolontariusz/wolontariusz1</small>
      </div>
    );
  }

  const role = user.ROLE || user.role;

  // ================= PANEL GŁÓWNY =================
  return (
    <div style={{ padding: '20px', fontFamily: 'sans-serif' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <h2>Panel Królików - Uszakowo</h2>
        <div>
          Zalogowany: <b>{user.USERNAME || user.username}</b> ({role}){' '}
          <button onClick={() => setUser(null)}>Wyloguj</button>
        </div>
      </div>

      <hr />

      {/* WYSZUKIWARKA (SQL Injection po stronie backendu) */}
      <h3>Lista królików</h3>
      <input
        placeholder="Szukaj po imieniu..."
        value={search}
        onChange={(e) => {
          setSearch(e.target.value);
          fetchRabbits(e.target.value);
        }}
      />

      {/* TABELA KRÓLIKÓW */}
      <table border="1" cellPadding="6" style={{ marginTop: '10px', borderCollapse: 'collapse' }}>
        <thead>
          <tr>
            <th>ID</th>
            <th>Imię</th>
            <th>Rasa</th>
            <th>Uwagi zdrowotne</th>
            {role === 'ADMIN' && <th>Akcje</th>}
          </tr>
        </thead>
        <tbody>
          {rabbits.map((r) => {
            const id = r.ID || r.id;
            const notes = r.HEALTH_NOTES || r.health_notes || '';
            return (
              <tr key={id}>
                <td>{id}</td>
                <td>{r.NAME || r.name}</td>
                <td>{r.BREED || r.breed}</td>
                <td>{notes}</td>
                {role === 'ADMIN' && (
                  <td>
                    <button onClick={() => setEditingRabbit(r)}>Edytuj</button>{' '}
                    <button onClick={() => handleDeleteRabbit(id)}>Usuń</button>
                  </td>
                )}
              </tr>
            );
          })}
        </tbody>
      </table>

      {/* FORMULARZ DODAWANIA / EDYCJI (widoczny tylko dla ADMINA) */}
      {role === 'ADMIN' && (
        <div style={{ marginTop: '20px', border: '1px solid #ccc', padding: '10px' }}>
          <h4>{editingRabbit ? 'Edytuj królika' : 'Dodaj nowego królika'}</h4>
          {editingRabbit ? (
            <form onSubmit={handleUpdateRabbit}>
              <input
                value={editingRabbit.NAME || editingRabbit.name}
                onChange={(e) => setEditingRabbit({ ...editingRabbit, NAME: e.target.value, name: e.target.value })}
              />
              <input
                value={editingRabbit.BREED || editingRabbit.breed}
                onChange={(e) => setEditingRabbit({ ...editingRabbit, BREED: e.target.value, breed: e.target.value })}
              />
              <input
                value={editingRabbit.HEALTH_NOTES || editingRabbit.health_notes}
                onChange={(e) =>
                  setEditingRabbit({ ...editingRabbit, HEALTH_NOTES: e.target.value, health_notes: e.target.value })
                }
              />
              <button type="submit">Zapisz</button>
              <button type="button" onClick={() => setEditingRabbit(null)}>Anuluj</button>
            </form>
          ) : (
            <form onSubmit={handleAddRabbit}>
              <input
                placeholder="Imię"
                value={newRabbit.name}
                onChange={(e) => setNewRabbit({ ...newRabbit, name: e.target.value })}
              />
              <input
                placeholder="Rasa"
                value={newRabbit.breed}
                onChange={(e) => setNewRabbit({ ...newRabbit, breed: e.target.value })}
              />
              <input
                placeholder="Uwagi zdrowotne"
                value={newRabbit.health_notes}
                onChange={(e) => setNewRabbit({ ...newRabbit, health_notes: e.target.value })}
              />
              <button type="submit">Dodaj</button>
            </form>
          )}
        </div>
      )}

      <hr />

      {/* SEKCJA SUGESTII */}
      <h3>Sugestie pracowników</h3>

      {/* FORMULARZ SUGESTII (widoczny tylko dla EMPLOYEE) */}
      {role === 'EMPLOYEE' && (
        <form onSubmit={handleAddSuggestion} style={{ marginBottom: '15px' }}>
          <select value={selectedRabbitId} onChange={(e) => setSelectedRabbitId(e.target.value)}>
            {rabbits.map((r) => {
              const id = r.ID || r.id;
              return (
                <option key={id} value={id}>
                  {r.NAME || r.name}
                </option>
              );
            })}
          </select>{' '}
          <input
            placeholder="Treść sugestii..."
            value={suggestionContent}
            onChange={(e) => setSuggestionContent(e.target.value)}
            style={{ width: '300px' }}
          />{' '}
          <button type="submit">Wyślij sugestię</button>
        </form>
      )}

      <ul>
        {suggestions.map((s) => (
          <li key={s.ID || s.id}>
            <b>[{s.RABBIT_NAME || s.rabbit_name}]</b> (autor: {s.AUTHOR_NAME || s.author_name}):{' '}
            <span>{s.CONTENT || s.content}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}