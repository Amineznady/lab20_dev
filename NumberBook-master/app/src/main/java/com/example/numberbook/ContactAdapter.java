package com.example.numberbook;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {

    private final List<Contact> contacts = new ArrayList<>();

    public ContactAdapter(List<Contact> initialContacts) {
        replaceItems(initialContacts);
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        Contact contact = contacts.get(position);
        String name = safeText(contact.getName(), "Contact inconnu");
        String phone = safeText(contact.getPhone(), "Numéro indisponible");

        holder.tvName.setText(name);
        holder.tvPhone.setText(phone);
        holder.tvInitial.setText(name.substring(0, 1).toUpperCase());
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    public void updateData(List<Contact> newContacts) {
        replaceItems(newContacts);
        notifyDataSetChanged();
    }

    private void replaceItems(List<Contact> newContacts) {
        contacts.clear();
        if (newContacts != null) {
            contacts.addAll(newContacts);
        }
    }

    private String safeText(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    static class ContactViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitial, tvName, tvPhone;

        ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            tvInitial = itemView.findViewById(R.id.tvInitial);
            tvName = itemView.findViewById(R.id.tvName);
            tvPhone = itemView.findViewById(R.id.tvPhone);
        }
    }
}
