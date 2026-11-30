import { useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Stack,
  Tab,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Tabs,
  Typography,
} from '@mui/material';
import { AppShell } from '../../components/AppShell';
import { PageHeader } from '../../components/PageHeader';
import { useAuth } from '../../contexts/AuthContext';
import {
  importDjerbaProspects,
  subscribeToRestaurantLeads,
  updateLeadStatus,
} from '../../services/leadsService';
import {
  reviewPartnerApplication,
  subscribeToAllApplications,
} from '../../services/partnerApplicationService';
import type { LeadStatus, RestaurantApplication, RestaurantLead } from '../../types/models';

export function AdminApplicationsPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState(0);
  const [applications, setApplications] = useState<RestaurantApplication[]>([]);
  const [leads, setLeads] = useState<RestaurantLead[]>([]);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const unsubApps = subscribeToAllApplications(setApplications, (e) => setError(e.message));
    const unsubLeads = subscribeToRestaurantLeads(setLeads, (e) => setError(e.message));
    return () => {
      unsubApps();
      unsubLeads();
    };
  }, []);

  const handleReview = async (
    appItem: RestaurantApplication,
    nextStatus: 'UNDER_REVIEW' | 'NEEDS_INFORMATION' | 'APPROVED' | 'REJECTED',
  ) => {
    if (!user?.uid || !appItem.id) return;
    setBusyId(appItem.id);
    setError(null);
    setFeedback(null);
    try {
      const res = await reviewPartnerApplication({
        application: appItem,
        nextStatus,
        reviewerUid: user.uid,
        activateRestaurant: nextStatus === 'APPROVED',
      });
      setFeedback(
        res.restaurantId
          ? `Approved ${appItem.restaurantName} and created restaurant ${res.restaurantId}.`
          : `Updated ${appItem.restaurantName} to ${nextStatus}.`,
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Review failed.');
    } finally {
      setBusyId(null);
    }
  };

  const handleImportLeads = async () => {
    setError(null);
    setFeedback(null);
    try {
      const existing = new Set(leads.map((l) => l.businessName.toLowerCase()));
      const added = await importDjerbaProspects(existing);
      setFeedback(`Imported ${added} verified Djerba prospecting leads (PROSPECT, non-partner).`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to import leads.');
    }
  };

  const handleLeadStatus = async (leadId: string, status: LeadStatus) => {
    try {
      await updateLeadStatus(leadId, status);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to update lead.');
    }
  };

  return (
    <AppShell title="Onboarding & Prospects">
      <Stack spacing={3}>
        <PageHeader
          title="Partner Applications & Djerba Prospects"
          subtitle="Verify incoming restaurant partner applications and manage non-partner Djerba prospecting leads."
        />

        {error && <Alert severity="error">{error}</Alert>}
        {feedback && <Alert severity="success">{feedback}</Alert>}

        <Tabs value={tab} onChange={(_, v) => setTab(v)}>
          <Tab label={`Partner Applications (${applications.length})`} />
          <Tab label={`Djerba Prospect Leads (${leads.length})`} />
        </Tabs>

        {tab === 0 ? (
          <Stack spacing={2}>
            {applications.length === 0 ? (
              <Alert severity="info">No partner applications submitted yet.</Alert>
            ) : (
              applications.map((a) => (
                <Card key={a.id} variant="outlined">
                  <CardContent>
                    <Stack
                      direction={{ xs: 'column', sm: 'row' }}
                      sx={{ justifyContent: 'space-between', alignItems: { sm: 'center' }, gap: 2 }}
                    >
                      <Box>
                        <Typography variant="h3">{a.restaurantName}</Typography>
                        <Typography variant="body2" color="text.secondary">
                          {a.cuisineCategory} • {a.address} • {a.contactName} ({a.phone})
                        </Typography>
                        <Typography variant="caption" color="text.secondary">
                          Proposed Commission: {(a.proposedCommissionRate * 100).toFixed(1)}% • Terms:{' '}
                          {a.termsAccepted ? 'Accepted' : 'Pending'}
                        </Typography>
                      </Box>
                      <Stack direction="row" spacing={1} flexWrap="wrap">
                        <Chip label={a.status} color="primary" size="small" />
                        <Button
                          size="small"
                          variant="outlined"
                          disabled={busyId === a.id}
                          onClick={() => handleReview(a, 'UNDER_REVIEW')}
                        >
                          Review
                        </Button>
                        <Button
                          size="small"
                          variant="outlined"
                          disabled={busyId === a.id}
                          onClick={() => handleReview(a, 'NEEDS_INFORMATION')}
                        >
                          Request Info
                        </Button>
                        <Button
                          size="small"
                          variant="contained"
                          color="secondary"
                          disabled={busyId === a.id}
                          onClick={() => handleReview(a, 'APPROVED')}
                        >
                          Approve
                        </Button>
                        <Button
                          size="small"
                          variant="outlined"
                          color="error"
                          disabled={busyId === a.id}
                          onClick={() => handleReview(a, 'REJECTED')}
                        >
                          Reject
                        </Button>
                      </Stack>
                    </Stack>
                  </CardContent>
                </Card>
              ))
            )}
          </Stack>
        ) : (
          <Stack spacing={2}>
            <Box>
              <Button variant="contained" onClick={handleImportLeads}>
                Import 20 Verified Djerba Prospects
              </Button>
            </Box>
            <Card variant="outlined">
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Business</TableCell>
                    <TableCell>Address</TableCell>
                    <TableCell>Category</TableCell>
                    <TableCell>Confidence</TableCell>
                    <TableCell>Status (Non-Partner)</TableCell>
                    <TableCell>Outreach</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {leads.map((l) => (
                    <TableRow key={l.id}>
                      <TableCell>
                        <Typography fontWeight={600}>{l.businessName}</Typography>
                        {l.phone && (
                          <Typography variant="caption" color="text.secondary">
                            {l.phone}
                          </Typography>
                        )}
                      </TableCell>
                      <TableCell>{l.address}</TableCell>
                      <TableCell>{l.cuisineCategory}</TableCell>
                      <TableCell>{l.confidence}</TableCell>
                      <TableCell>
                        <Chip label={l.status} size="small" />
                      </TableCell>
                      <TableCell>
                        <Stack direction="row" spacing={1}>
                          <Button
                            size="small"
                            onClick={() => l.id && handleLeadStatus(l.id, 'CONTACTED')}
                          >
                            Mark Contacted
                          </Button>
                          <Button
                            size="small"
                            color="error"
                            onClick={() => l.id && handleLeadStatus(l.id, 'DECLINED')}
                          >
                            Declined
                          </Button>
                        </Stack>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Card>
          </Stack>
        )}
      </Stack>
    </AppShell>
  );
}

