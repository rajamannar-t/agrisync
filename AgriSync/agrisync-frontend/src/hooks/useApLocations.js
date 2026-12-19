import { useEffect, useState } from 'react';
import { locationApi } from '../services/api.js';

export function useApLocations(districtId, mandalId) {
  const [districts, setDistricts] = useState([]);
  const [mandals, setMandals] = useState([]);
  const [villages, setVillages] = useState([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    locationApi.districts().then(setDistricts).catch(() => setDistricts([]));
  }, []);

  useEffect(() => {
    if (!districtId) { setMandals([]); return; }
    setLoading(true);
    locationApi.mandals(districtId).then(setMandals).catch(() => setMandals([])).finally(() => setLoading(false));
  }, [districtId]);

  useEffect(() => {
    if (!mandalId) { setVillages([]); return; }
    setLoading(true);
    locationApi.villages(mandalId).then(setVillages).catch(() => setVillages([])).finally(() => setLoading(false));
  }, [mandalId]);

  return { districts, mandals, villages, loading };
}
